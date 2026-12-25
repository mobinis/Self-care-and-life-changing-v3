package com.selfcarehero.nativeapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.selfcarehero.nativeapp.R
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.EcosystemGraphNode
import com.selfcarehero.nativeapp.domain.EcosystemNodeKind
import com.selfcarehero.nativeapp.domain.EmotionalWeather
import com.selfcarehero.nativeapp.domain.SelfCarePsychologyEngine
import com.selfcarehero.nativeapp.domain.ToolkitTab
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import kotlin.math.hypot

private fun weatherIcon(weather: EmotionalWeather): ImageVector = when (weather) {
    EmotionalWeather.SUNNY -> CairnIcons.Sun
    EmotionalWeather.BREEZY -> CairnIcons.Wind
    EmotionalWeather.CLOUDY -> CairnIcons.Compass
    EmotionalWeather.RAINY -> CairnIcons.CloudRain
    EmotionalWeather.TENDER -> CairnIcons.Heart
}

/**
 * Cozy illustrated Morning Sanctuary card with 5-state Emotional Weather check-in,
 * warm theme-adapted affirmation, suggested toolkit step, and 1-tap Pocket Wins Jar.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MorningSanctuaryHeroCard(
    weatherId: String,
    greeting: String,
    dateFmt: String,
    levelText: String,
    onSelectWeather: (String) -> Unit,
    onOpenToolkitTab: (ToolkitTab) -> Unit,
    onOpenPocketWins: () -> Unit,
    onEnableLowEnergy: () -> Unit,
    lowEnergyActive: Boolean,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val weather = remember(weatherId) { SelfCarePsychologyEngine.resolveWeather(weatherId) }
    val wPal = style.categoryPalette(weather.categoryKey)
    val joyPal = style.categoryPalette("joy")

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(style.cardCorner + 4.dp),
        color = style.surface,
        border = BorderStroke(1.dp, wPal.border),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Illustrated Gouache Banner with soft theme scrim for crisp readability
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.cairn_morning_sanctuary),
                    contentDescription = "Sunlit cozy desk with stacked cairn stones and warm tea",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    style.surface.copy(alpha = 0.12f),
                                    style.surface.copy(alpha = 0.62f),
                                    style.surface.copy(alpha = 0.96f)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(style.smallCorner),
                        color = style.surface.copy(alpha = 0.90f),
                        border = BorderStroke(1.dp, style.line),
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = CairnIcons.Calendar,
                                contentDescription = null,
                                tint = style.emberText,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = dateFmt,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                color = style.text
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(style.smallCorner))
                            .clickable(role = Role.Button, onClick = onOpenPocketWins)
                            .semantics {
                                contentDescription = "Pull a real win from Pocket Wins Jar"
                            },
                        shape = RoundedCornerShape(style.smallCorner),
                        color = joyPal.soft.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, joyPal.border),
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = CairnIcons.Sparkles,
                                contentDescription = null,
                                tint = joyPal.main,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Pocket Wins",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = joyPal.ink
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "$greeting · $levelText",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = style.displayFontFamily
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "How is your inner weather right now?",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                }
            }

            // Emotional Weather Check-In Strip + Affirmation
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EmotionalWeather.entries.forEach { w ->
                        val active = w == weather
                        val pal = style.categoryPalette(w.categoryKey)
                        Surface(
                            modifier = Modifier
                                .widthIn(min = 48.dp)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(style.controlCorner))
                                .clickable(role = Role.Tab) { onSelectWeather(w.id) }
                                .semantics {
                                    role = Role.Tab
                                    selected = active
                                    contentDescription = "${w.label}: ${w.shortNote}"
                                },
                            shape = RoundedCornerShape(style.controlCorner),
                            color = if (active) pal.soft else style.surfaceSunken,
                            border = BorderStroke(
                                width = if (active) 1.5.dp else 1.dp,
                                color = if (active) pal.main else style.line
                            ),
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = weatherIcon(w),
                                    contentDescription = null,
                                    tint = if (active) pal.main else style.text2,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = w.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (active) pal.ink else style.text2,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Compassionate affirmation box keyed to active weather
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    shape = RoundedCornerShape(style.cardCorner),
                    color = wPal.soft,
                    border = BorderStroke(1.dp, wPal.border),
                    tonalElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = weather.affirmation,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = style.displayFontFamily
                            ),
                            color = wPal.ink
                        )
                        Text(
                            text = weather.gentleAction,
                            style = MaterialTheme.typography.labelSmall,
                            color = wPal.ink.copy(alpha = 0.80f)
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CairnSecondaryButton(
                                onClick = { onOpenToolkitTab(weather.suggestedTab) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(
                                    imageVector = CairnIcons.ArrowRight,
                                    contentDescription = null,
                                    tint = wPal.main,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "Open ${weather.suggestedTab.label}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = style.text
                                )
                            }
                            if (weather.suggestLowEnergy && !lowEnergyActive) {
                                CairnSecondaryButton(
                                    onClick = onEnableLowEnergy,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(
                                        imageVector = CairnIcons.Shield,
                                        contentDescription = null,
                                        tint = style.emberText,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "Gentle Day Mode",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = style.emberText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interpersonal Warmth Pulse card on Today surfacing one due contact + 1-tap check-in,
 * the living Life Constellation graph, and Pocket Wins Jar.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WarmthPulseTodayCard(
    appState: AppState,
    todayIso: String = DateTimeUtils.todayStr(),
    onCheckInPerson: (String) -> Unit,
    onDraftNote: (String) -> Unit = {},
    onOpenConstellation: () -> Unit,
    onOpenPocketWins: () -> Unit,
    onOpenBoundaries: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val graph = remember(appState.relationshipContacts, appState.systems, appState.connectedDomains, todayIso) {
        SelfCarePsychologyEngine.computeLifeEcosystemGraph(appState, todayIso)
    }
    val rosePal = style.categoryPalette("relationships")
    val joyPal = style.categoryPalette("joy")
    val duePerson = graph.primaryDuePerson

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(style.cardCorner),
        color = style.surface,
        border = BorderStroke(1.dp, rosePal.border),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CategoryIconTile(category = "relationships", size = CategoryTileSize.MD) { tint ->
                        Icon(CairnIcons.HeartHandshake, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                    }
                    Column {
                        Text(
                            text = "Warmth & Connections",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = style.displayFontFamily
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = style.text,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = if (duePerson != null) {
                                "${graph.duePeopleCount} gentle check-in${if (graph.duePeopleCount == 1) "" else "s"} ready"
                            } else {
                                "${appState.relationshipContacts.size} people & ${appState.systems.orEmpty().size} systems woven together"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
                }
                CairnTagBadge(
                    text = "${graph.nodes.size} nodes",
                    tint = rosePal.ink,
                    background = rosePal.soft,
                    border = rosePal.border
                )
            }

            if (duePerson != null) {
                val elapsed = SelfCarePsychologyEngine.daysSinceSafe(duePerson.lastCheckInDate, todayIso)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(style.smallCorner + 2.dp),
                    color = rosePal.soft,
                    border = BorderStroke(1.dp, rosePal.border),
                    tonalElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Send a warm hello to ${duePerson.name}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = rosePal.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (elapsed >= 999) {
                                    "First check-in · every ${duePerson.targetCadenceDays}d"
                                } else {
                                    "Last talked ${elapsed}d ago · ${duePerson.preferredChannel.ifBlank { "message" }}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = rosePal.ink.copy(alpha = 0.80f)
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CairnPrimaryButton(
                                onClick = { onCheckInPerson(duePerson.id) },
                                containerColor = rosePal.main,
                                contentColor = style.onEmber,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(CairnIcons.Heart, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Said Hi", style = MaterialTheme.typography.labelMedium)
                            }
                            CairnSecondaryButton(
                                onClick = { onDraftNote(duePerson.id) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(CairnIcons.Sparkles, contentDescription = null, tint = rosePal.main, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Draft Note", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnSecondaryButton(
                    onClick = onOpenConstellation,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(CairnIcons.Share2, contentDescription = null, tint = rosePal.main, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Life Web", style = MaterialTheme.typography.labelMedium)
                }
                CairnSecondaryButton(
                    onClick = onOpenPocketWins,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(CairnIcons.Sparkles, contentDescription = null, tint = joyPal.main, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Pocket Wins", style = MaterialTheme.typography.labelMedium)
                }
                CairnSecondaryButton(
                    onClick = onOpenBoundaries,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(CairnIcons.Copy, contentDescription = null, tint = style.text2, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Kind Scripts", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

/**
 * Pocket Wins Jar dialog pulling real saved gratitude, reflections, kind deeds,
 * completed focus blocks, and kept wisdom from AppState — plus quick kindness logger.
 */
@Composable
fun PocketWinsDialog(
    appState: AppState,
    onDismiss: () -> Unit,
    onLogKindnessNote: (text: String, target: String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val wins = remember(appState.jr, appState.goodDeeds, appState.timeBlocks, appState.learnedItems) {
        SelfCarePsychologyEngine.collectPocketWins(appState)
    }
    var winIndex by rememberSaveable { mutableIntStateOf(0) }
    val activeWin = wins.getOrElse(winIndex % wins.size.coerceAtLeast(1)) { wins.first() }
    val winPal = style.categoryPalette(activeWin.categoryKey)
    val joyPal = style.categoryPalette("joy")

    var kindnessInput by rememberSaveable { mutableStateOf("") }
    var targetSelf by rememberSaveable { mutableStateOf(true) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .imePadding(),
            shape = RoundedCornerShape(20.dp),
            color = style.surface,
            border = BorderStroke(1.dp, joyPal.border),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.cairn_self_love_garden),
                        contentDescription = "Sunlit cozy reading nook with flowers, linen blanket, and stacked stones",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        style.surface.copy(alpha = 0.10f),
                                        style.surface.copy(alpha = 0.88f)
                                    )
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(48.dp)
                            .clip(RoundedCornerShape(style.controlCorner))
                            .clickable(role = Role.Button, onClick = onDismiss)
                            .semantics { contentDescription = "Close Pocket Wins Jar" },
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            modifier = Modifier.size(36.dp),
                            shape = RoundedCornerShape(style.controlCorner),
                            color = style.surface.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, style.line),
                            tonalElevation = 0.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(CairnIcons.X, contentDescription = null, tint = style.text2, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = "Pocket Wins Jar",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = style.displayFontFamily
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = style.text,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = "${wins.size} real moments of proof & care collected",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    }
                }

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { liveRegion = LiveRegionMode.Polite },
                        shape = RoundedCornerShape(style.cardCorner),
                        color = winPal.soft,
                        border = BorderStroke(1.dp, winPal.border),
                        tonalElevation = 0.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CategoryGlyph(category = activeWin.categoryKey, size = 15.dp, tint = winPal.main)
                                    Text(
                                        text = activeWin.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = winPal.ink
                                    )
                                }
                                if (activeWin.date.isNotBlank()) {
                                    Text(
                                        text = activeWin.date,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                        color = winPal.ink.copy(alpha = 0.72f)
                                    )
                                }
                            }
                            Text(
                                text = "\"${activeWin.detail}\"",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = style.displayFontFamily
                                ),
                                color = winPal.ink
                            )
                        }
                    }

                    CairnPrimaryButton(
                        onClick = { winIndex = (winIndex + 1) % wins.size.coerceAtLeast(1) },
                        containerColor = joyPal.main,
                        contentColor = style.onEmber,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(CairnIcons.RefreshCw, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pull another note", style = MaterialTheme.typography.labelLarge)
                    }

                    HorizontalDivider(color = style.line, thickness = 1.dp)

                    Text(
                        text = "Drop a tiny kindness into the jar",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CairnSelectChip(
                            label = "For myself",
                            icon = CairnIcons.Sparkles,
                            selected = targetSelf,
                            isEmberHighlight = true,
                            onClick = { targetSelf = true },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        )
                        CairnSelectChip(
                            label = "For someone",
                            icon = CairnIcons.Heart,
                            selected = !targetSelf,
                            isEmberHighlight = false,
                            onClick = { targetSelf = false },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        )
                    }
                    OutlinedTextField(
                        value = kindnessInput,
                        onValueChange = { kindnessInput = it },
                        singleLine = true,
                        label = { Text("Small act of care or win") },
                        placeholder = {
                            Text(if (targetSelf) "e.g., Made tea and rested without guilt" else "e.g., Sent a quick note to check on a friend")
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    CairnSecondaryButton(
                        onClick = {
                            if (kindnessInput.isNotBlank()) {
                                onLogKindnessNote(kindnessInput.trim(), if (targetSelf) "self" else "other")
                                kindnessInput = ""
                            }
                        },
                        enabled = kindnessInput.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Save to Pocket Jar", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

/**
 * Interactive Life Ecosystem Constellation dialog connecting You, People, Systems,
 * Life Domains, Habits, and Saved Wisdom on a gentle radial canvas with curved Bézier links
 * and 1-tap actions to nurture any selected node.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LivingConstellationDialog(
    appState: AppState,
    todayIso: String = DateTimeUtils.todayStr(),
    onDismiss: () -> Unit,
    onCheckInPerson: (String) -> Unit,
    onToggleHabit: (String) -> Unit,
    onOpenReflect: () -> Unit,
    onOpenGrowthSystems: () -> Unit,
    onOpenPocketWins: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val graph = remember(appState.relationshipContacts, appState.systems, appState.connectedDomains, appState.nodes, appState.ev, appState.learnedItems, todayIso) {
        SelfCarePsychologyEngine.computeLifeEcosystemGraph(appState, todayIso)
    }
    var selectedNodeId by rememberSaveable { mutableStateOf("self:center") }
    val selectedNode = remember(graph.nodes, selectedNodeId) {
        graph.nodes.firstOrNull { it.id == selectedNodeId } ?: graph.nodes.first()
    }
    val selectedPal = style.categoryPalette(selectedNode.categoryKey)
    val connectedEdges = remember(graph.edges, selectedNode.id) {
        graph.edges.filter { it.fromId == selectedNode.id || it.toId == selectedNode.id }
    }
    val reusablePath = remember { Path() }
    val rosePal = style.categoryPalette("relationships")

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(horizontal = 12.dp, vertical = 20.dp)
                .imePadding(),
            shape = RoundedCornerShape(20.dp),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Header banner with cozy teacup constellation art
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(124.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.cairn_connections_hearth),
                        contentDescription = "Two warm ceramic teacups surrounded by eucalyptus and delicate golden threads",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        style.surface.copy(alpha = 0.16f),
                                        style.surface.copy(alpha = 0.94f)
                                    )
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(48.dp)
                            .clip(RoundedCornerShape(style.controlCorner))
                            .clickable(role = Role.Button, onClick = onDismiss)
                            .semantics { contentDescription = "Close Life Constellation" },
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            modifier = Modifier.size(36.dp),
                            shape = RoundedCornerShape(style.controlCorner),
                            color = style.surface.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, style.line),
                            tonalElevation = 0.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(CairnIcons.X, contentDescription = null, tint = style.text2, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "Living Life Web",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = style.displayFontFamily
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = style.text,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = "See how your relationships, systems, habits, and reflections nourish one another.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    }
                }

                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Interactive Radial Constellation Canvas
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(style.cardCorner),
                        color = style.surfaceSunken,
                        border = BorderStroke(1.dp, style.line),
                        tonalElevation = 0.dp
                    ) {
                        val nodeColorMap = graph.nodes.associate { n ->
                            n.id to style.categoryPalette(n.categoryKey).main
                        }
                        val nodeSoftMap = graph.nodes.associate { n ->
                            n.id to style.categoryPalette(n.categoryKey).soft
                        }
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(250.dp)
                                .pointerInput(graph.nodes) {
                                    detectTapGestures { tap ->
                                        val hit = graph.nodes.minByOrNull { node ->
                                            hypot(tap.x - node.nx * size.width, tap.y - node.ny * size.height)
                                        }
                                        if (hit != null) {
                                            val dist = hypot(tap.x - hit.nx * size.width, tap.y - hit.ny * size.height)
                                            if (dist <= 44.dp.toPx()) {
                                                selectedNodeId = hit.id
                                            }
                                        }
                                    }
                                }
                                .semantics {
                                    contentDescription = "Interactive radial constellation with ${graph.nodes.size} life nodes. Use chips below to pick any node with TalkBack."
                                }
                        ) {
                            val w = size.width
                            val h = size.height
                            val center = Offset(w * 0.50f, h * 0.50f)

                            // Gentle orbital rings
                            drawCircle(
                                color = style.line.copy(alpha = 0.55f),
                                radius = minOf(w, h) * 0.25f,
                                center = center,
                                style = Stroke(width = 1.dp.toPx())
                            )
                            drawCircle(
                                color = style.line.copy(alpha = 0.40f),
                                radius = minOf(w, h) * 0.41f,
                                center = center,
                                style = Stroke(width = 1.dp.toPx())
                            )

                            // Curved Bézier connections
                            val byId = graph.nodes.associateBy { it.id }
                            graph.edges.forEach { edge ->
                                val a = byId[edge.fromId] ?: return@forEach
                                val b = byId[edge.toId] ?: return@forEach
                                val isHighlighted = edge.fromId == selectedNode.id || edge.toId == selectedNode.id
                                val start = Offset(a.nx * w, a.ny * h)
                                val end = Offset(b.nx * w, b.ny * h)
                                val mid = Offset(
                                    x = (start.x + end.x) / 2f + (center.x - (start.x + end.x) / 2f) * 0.24f,
                                    y = (start.y + end.y) / 2f + (center.y - (start.y + end.y) / 2f) * 0.24f
                                )
                                reusablePath.reset()
                                reusablePath.moveTo(start.x, start.y)
                                reusablePath.quadraticBezierTo(mid.x, mid.y, end.x, end.y)
                                drawPath(
                                    path = reusablePath,
                                    color = if (isHighlighted) selectedPal.main.copy(alpha = 0.85f) else style.lineStrong.copy(alpha = 0.45f),
                                    style = Stroke(
                                        width = if (isHighlighted) 2.2.dp.toPx() else 1.1.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                )
                            }

                            // Nodes
                            graph.nodes.forEach { node ->
                                val pos = Offset(node.nx * w, node.ny * h)
                                val mainCol = nodeColorMap[node.id] ?: style.ember
                                val softCol = nodeSoftMap[node.id] ?: style.surface
                                val isSelected = node.id == selectedNode.id
                                val baseR = when (node.kind) {
                                    EcosystemNodeKind.SELF -> 19.dp.toPx()
                                    EcosystemNodeKind.PERSON, EcosystemNodeKind.SYSTEM -> 13.dp.toPx()
                                    else -> 10.dp.toPx()
                                }
                                if (isSelected || node.isDue) {
                                    drawCircle(
                                        color = if (node.isDue) rosePal.main.copy(alpha = 0.26f) else mainCol.copy(alpha = 0.22f),
                                        radius = baseR + 7.dp.toPx(),
                                        center = pos
                                    )
                                }
                                drawCircle(
                                    color = softCol,
                                    radius = baseR,
                                    center = pos
                                )
                                drawCircle(
                                    color = mainCol,
                                    radius = baseR,
                                    center = pos,
                                    style = Stroke(width = if (isSelected) 2.6.dp.toPx() else 1.6.dp.toPx())
                                )
                                drawCircle(
                                    color = mainCol,
                                    radius = if (node.kind == EcosystemNodeKind.SELF) 5.5.dp.toPx() else 3.5.dp.toPx(),
                                    center = pos
                                )
                            }
                        }
                    }

                    // Accessible node selector chips (48dp touch targets for TalkBack & quick switching)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        graph.nodes.forEach { node ->
                            val active = node.id == selectedNode.id
                            val pal = style.categoryPalette(node.categoryKey)
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(style.controlCorner))
                                    .clickable(role = Role.Tab) { selectedNodeId = node.id }
                                    .semantics {
                                        role = Role.Tab
                                        selected = active
                                        contentDescription = "${node.label}, ${node.subtitle}"
                                    },
                                shape = RoundedCornerShape(style.controlCorner),
                                color = if (active) pal.soft else style.surfaceSunken,
                                border = BorderStroke(
                                    width = if (active) 1.5.dp else 1.dp,
                                    color = if (active) pal.main else style.line
                                ),
                                tonalElevation = 0.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(pal.main)
                                    )
                                    Text(
                                        text = node.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (active) pal.ink else style.text2,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Selected Node Detail Card + Real 1-Tap Action
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { liveRegion = LiveRegionMode.Polite },
                        shape = RoundedCornerShape(style.cardCorner),
                        color = selectedPal.soft,
                        border = BorderStroke(1.dp, selectedPal.border),
                        tonalElevation = 0.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CategoryIconTile(category = selectedNode.categoryKey, size = CategoryTileSize.SM)
                                    Column {
                                        Text(
                                            text = selectedNode.label,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = style.displayFontFamily
                                            ),
                                            fontWeight = FontWeight.SemiBold,
                                            color = selectedPal.ink
                                        )
                                        Text(
                                            text = selectedNode.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = selectedPal.ink.copy(alpha = 0.80f)
                                        )
                                    }
                                }
                                CairnTagBadge(
                                    text = "${connectedEdges.size} links",
                                    tint = selectedPal.ink,
                                    background = style.surface.copy(alpha = 0.80f),
                                    border = selectedPal.border
                                )
                            }
                            Text(
                                text = selectedNode.statusNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = selectedPal.ink
                            )
                            if (connectedEdges.isNotEmpty()) {
                                val summary = connectedEdges.take(3).joinToString(" · ") { it.relation }
                                Text(
                                    text = summary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = selectedPal.ink.copy(alpha = 0.80f)
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            NodeActionRow(
                                node = selectedNode,
                                onCheckInPerson = onCheckInPerson,
                                onToggleHabit = onToggleHabit,
                                onOpenReflect = {
                                    onDismiss()
                                    onOpenReflect()
                                },
                                onOpenGrowthSystems = {
                                    onDismiss()
                                    onOpenGrowthSystems()
                                },
                                onOpenPocketWins = {
                                    onDismiss()
                                    onOpenPocketWins()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NodeActionRow(
    node: EcosystemGraphNode,
    onCheckInPerson: (String) -> Unit,
    onToggleHabit: (String) -> Unit,
    onOpenReflect: () -> Unit,
    onOpenGrowthSystems: () -> Unit,
    onOpenPocketWins: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    when (node.kind) {
        EcosystemNodeKind.PERSON -> {
            CairnPrimaryButton(
                onClick = { onCheckInPerson(node.entityId) },
                containerColor = style.categoryPalette("relationships").main,
                contentColor = style.onEmber,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(CairnIcons.Heart, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Log Warm Check-In", style = MaterialTheme.typography.labelLarge)
            }
        }
        EcosystemNodeKind.HABIT -> {
            CairnPrimaryButton(
                onClick = { onToggleHabit(node.entityId) },
                containerColor = style.ember,
                contentColor = style.onEmber,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(CairnIcons.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Log Today's Practice", style = MaterialTheme.typography.labelLarge)
            }
        }
        EcosystemNodeKind.SYSTEM, EcosystemNodeKind.DOMAIN -> {
            CairnSecondaryButton(
                onClick = onOpenGrowthSystems,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(CairnIcons.Compass, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Open Growth Studio", style = MaterialTheme.typography.labelLarge)
            }
        }
        EcosystemNodeKind.WISDOM -> {
            CairnSecondaryButton(
                onClick = onOpenReflect,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(CairnIcons.BookOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Review in Reflect", style = MaterialTheme.typography.labelLarge)
            }
        }
        EcosystemNodeKind.SELF -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnPrimaryButton(
                    onClick = onOpenPocketWins,
                    containerColor = style.categoryPalette("joy").main,
                    contentColor = style.onEmber,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(CairnIcons.Sparkles, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Pocket Wins", style = MaterialTheme.typography.labelMedium)
                }
                CairnSecondaryButton(
                    onClick = onOpenReflect,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(CairnIcons.Heart, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Reflect", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
