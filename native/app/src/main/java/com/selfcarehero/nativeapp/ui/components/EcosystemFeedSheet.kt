package com.selfcarehero.nativeapp.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.EcosystemRippleEvent
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.CairnSectionKicker
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EcosystemFeedModal(
    feed: List<EcosystemRippleEvent>,
    onDismiss: () -> Unit,
    onUndoRipple: (String) -> Unit,
    onNavigateToHub: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    var selectedFilter by rememberSaveable { mutableStateOf("all") }
    val today = remember { DateTimeUtils.todayStr() }

    val filterChips = remember {
        listOf(
            "all" to "All",
            "workout" to "Workouts",
            "reading" to "Reading",
            "roadmap" to "Roadmap",
            "system" to "Systems",
            "focus" to "Focus",
            "habit" to "Habits",
            "targets" to "Targets",
            "compounding" to "Compounding",
            "wellbeing" to "Digital",
            "impact" to "Impact",
            "recall" to "Recall",
            "breath" to "Breath"
        )
    }

    val filteredFeed = remember(feed, selectedFilter) {
        if (selectedFilter == "all") feed
        else feed.filter { ev ->
            val aliases = when (selectedFilter) {
                "habit" -> setOf("habit", "habits")
                "system" -> setOf("system", "systems")
                "wellbeing" -> setOf("wellbeing", "digital")
                "focus" -> setOf("focus", "time_blocking")
                else -> setOf(selectedFilter)
            }
            aliases.any { alias ->
                ev.sourceHub.equals(alias, ignoreCase = true) ||
                    ev.affectedHubs.any { it.equals(alias, ignoreCase = true) }
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp,
            modifier = modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Unified Ecosystem Feed",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = "${feed.size} cross-hub ripples logged",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    }
                    CairnSecondaryButton(
                        onClick = onDismiss,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Close", style = MaterialTheme.typography.labelMedium)
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Filter horizontal row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    filterChips.forEach { (key, label) ->
                        CairnSelectChip(
                            label = label,
                            selected = selectedFilter == key,
                            onClick = { selectedFilter = key },
                            isEmberHighlight = true
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = style.line)

                // Feed List
                if (filteredFeed.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "No ripples logged yet",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium,
                                color = style.text
                            )
                            Text(
                                text = "Complete habits, workouts, reading, or focus sprints to see connected ecosystem cascades here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2,
                                maxLines = 3
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 18.dp),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredFeed, key = { it.id }) { item ->
                            EcosystemFeedCard(
                                item = item,
                                isToday = item.dateStr == today,
                                onUndo = { onUndoRipple(item.id) },
                                onNavigateToHub = { onNavigateToHub(item.sourceHub) }
                            )
                        }
                    }
                }

                HorizontalDivider(color = style.line)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "1-tap undo rolls back affected targets and XP.",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text3
                    )
                    CairnPrimaryButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Done")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EcosystemFeedCard(
    item: EcosystemRippleEvent,
    isToday: Boolean,
    onUndo: () -> Unit,
    onNavigateToHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current

    val icon = when (item.sourceHub.lowercase()) {
        "workout", "body" -> "💪"
        "reading", "study" -> "📖"
        "roadmap" -> "🗺️"
        "system" -> "⚙️"
        "focus" -> "⏱️"
        "habit" -> "💧"
        "wellbeing" -> "📱"
        "impact" -> "🌱"
        "recall" -> "🧠"
        "breath" -> "🌬️"
        else -> "✨"
    }

    CairnCard(
        modifier = modifier.fillMaxWidth(),
        color = if (item.isUndone) style.surfaceSunken else style.surfaceRaised,
        borderColor = if (item.isUndone) style.line else style.lineStrong
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            // Header Row: Icon + Title + XP Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = icon, style = MaterialTheme.typography.titleMedium)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.actionTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (item.isUndone) style.text3 else style.text,
                            textDecoration = if (item.isUndone) TextDecoration.LineThrough else TextDecoration.None,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${if (isToday) "Today" else item.dateStr} · Hub: ${item.sourceHub.replaceFirstChar { it.uppercase() }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text3
                        )
                    }
                }
                if (item.xpDelta > 0) {
                    CairnTagBadge(
                        text = "+${item.xpDelta} XP",
                        isEmber = !item.isUndone
                    )
                }
            }

            // Summary text
            Text(
                text = item.summary,
                style = MaterialTheme.typography.bodySmall,
                color = if (item.isUndone) style.text3 else style.text2
            )

            // Affected hubs chips
            if (item.affectedHubs.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    item.affectedHubs.forEach { hub ->
                        CairnSunkenBox(
                            cornerRadius = style.controlCorner,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            fillMaxWidth = false
                        ) {
                            Text(
                                text = "→ $hub",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                color = style.emberText
                            )
                        }
                    }
                }
            }

            // Action row: Undo & View Hub
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (item.isUndone) {
                    Text(
                        text = "Undone",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text3
                    )
                } else {
                    CairnSecondaryButton(
                        onClick = onNavigateToHub,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("View Hub", style = MaterialTheme.typography.labelSmall)
                    }
                    Spacer(Modifier.width(8.dp))
                    CairnSecondaryButton(
                        onClick = onUndo,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Undo", style = MaterialTheme.typography.labelSmall, color = style.warn)
                    }
                }
            }
        }
    }
}
