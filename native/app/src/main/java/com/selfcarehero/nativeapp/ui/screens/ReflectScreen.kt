package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.AffectLabelOption
import com.selfcarehero.nativeapp.domain.AnalyticsAndReviewEngine
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.HabitAutomaticityAndCbtEngine
import com.selfcarehero.nativeapp.domain.LifeSystemEngine
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.PinLockGateScreen
import kotlin.math.roundToInt

private data class FranklinVirtueSpec(val key: String, val name: String, val motto: String, val icon: String)

private val FRANKLIN_VIRTUES = listOf(
    FranklinVirtueSpec("temperance", "Temperance", "Eat not to dullness; drink not to elevation.", "🍵"),
    FranklinVirtueSpec("silence", "Silence", "Speak not but what may benefit others or yourself.", "🤫"),
    FranklinVirtueSpec("order", "Order", "Let all your things have their places and times.", "📐"),
    FranklinVirtueSpec("resolution", "Resolution", "Resolve to perform what you ought without fail.", "⚔️"),
    FranklinVirtueSpec("frugality", "Frugality", "Waste nothing; spend only to do good.", "🪙"),
    FranklinVirtueSpec("industry", "Industry", "Lose no time; stay employed in useful work.", "⚡"),
    FranklinVirtueSpec("sincerity", "Sincerity", "Use no hurtful deceit; speak justly.", "💎"),
    FranklinVirtueSpec("justice", "Justice", "Wrong none by injury or omitting duty.", "⚖️"),
    FranklinVirtueSpec("moderation", "Moderation", "Avoid extremes; forbear resentment.", "🕊️"),
    FranklinVirtueSpec("cleanliness", "Cleanliness", "Tolerate no uncleanliness in body or space.", "🧼"),
    FranklinVirtueSpec("tranquility", "Tranquility", "Be not disturbed at trifles or common accidents.", "🌊"),
    FranklinVirtueSpec("chastity", "Chastity", "Honor bodily integrity and self-restraint.", "🛡️"),
    FranklinVirtueSpec("humility", "Humility", "Keep the ego quiet and stay teachable.", "🌱")
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReflectScreen(
    viewModel: SanctuaryViewModel,
    onNavigate: (SanctuaryRoute) -> Unit,
    onOpenBreathPacer: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appState by viewModel.appState.collectAsState()
    val prefs by viewModel.prefs.collectAsState()
    val isUnlocked by viewModel.isUnlocked.collectAsState()
    val today = remember { DateTimeUtils.todayStr() }
    val lockoutState = com.selfcarehero.nativeapp.domain.PinLockoutState(
        failedAttempts = prefs.pinFailedAttempts,
        lockedUntilEpochMs = prefs.pinLockedUntilEpochMs
    )
    val biometricEnabled = appState.biometricUnlockEnabled == true || prefs.biometricUnlockEnabled

    if (appState.pinLockEnabled && appState.lockJournal && !isUnlocked && appState.pinHash.isNotBlank()) {
        PinLockGateScreen(
            modifier = modifier,
            title = "Private Reflection",
            subtitle = "Enter your 4-digit PIN to read or write journal entries",
            storedHash = appState.pinHash,
            lockoutState = lockoutState,
            biometricEnabled = biometricEnabled,
            onAttemptPin = { viewModel.verifyPinWithRateLimit(it) },
            onUnlocked = { viewModel.markUnlocked() },
            onDismiss = onBack
        )
        return
    }

    var subTab by rememberSaveable { mutableStateOf("journal") }
    var mood by rememberSaveable { mutableIntStateOf(3) }
    var entryText by rememberSaveable { mutableStateOf("") }
    var tagInput by rememberSaveable { mutableStateOf("#focus, #peace") }
    var reviewWizardType by remember { mutableStateOf<String?>(null) }
    var reviewPinGateFor by remember { mutableStateOf<String?>(null) }

    var deedTarget by rememberSaveable { mutableStateOf("others") }
    var deedText by rememberSaveable { mutableStateOf("") }
    var recallIdx by rememberSaveable { mutableIntStateOf(0) }

    val moods = listOf(
        Triple(0, "😞", "Difficult"),
        Triple(1, "😕", "Low"),
        Triple(2, "😐", "Neutral"),
        Triple(3, "🙂", "Good"),
        Triple(4, "😄", "Great")
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SanctuarySectionCard(title = "DAILY REFLECTION & MINDFULNESS") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "journal" to "Journal",
                        "reviews" to "Reviews",
                        "virtues" to "Virtues",
                        "recall" to "Recall Deck",
                        "kindness" to "Kindness"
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
        }

        when (subTab) {
            "journal" -> {
                item {
                    SanctuarySectionCard(title = "DAILY MOOD CHECK-IN") {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            moods.forEach { (lvl, em, lbl) ->
                                val isMoodSelected = mood == lvl
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 56.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(role = Role.RadioButton) {
                                            mood = lvl
                                            viewModel.saveJournalEntry("Mood check-in: $lbl", lvl, listOf("#mood_checkin"))
                                        }
                                        .semantics(mergeDescendants = true) {
                                            role = Role.RadioButton
                                            selected = isMoodSelected
                                            contentDescription = "Mood $lbl"
                                        },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isMoodSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, if (isMoodSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                                ) {
                                    Column(modifier = Modifier.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(em, fontSize = 20.sp)
                                        Text(lbl, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    var selectedAffect by remember { mutableStateOf<AffectLabelOption?>(null) }
                    val thoughtMatches = remember(entryText) {
                        HabitAutomaticityAndCbtEngine.analyzeJournalThoughtPatterns(entryText)
                    }
                    SanctuarySectionCard(
                        title = "JOURNAL EDITOR",
                        actionLabel = "Insert Accomplishments",
                        onAction = {
                            val habitsToday = appState.ev.filter { it.d == today }.mapNotNull { ev ->
                                appState.nodes.firstOrNull { it.id == ev.n }?.n
                            }.distinct()
                            val blocksDone = appState.timeBlocks.orEmpty().filter { it.date == today && (it.completed || it.outcome == "completed") }.map { it.title }
                            val snippet = buildString {
                                append("Today's Wins ($today):")
                                if (habitsToday.isNotEmpty()) append("\n• Habits: ${habitsToday.joinToString(", ")}")
                                if (blocksDone.isNotEmpty()) append("\n• Focus Blocks: ${blocksDone.joinToString(", ")}")
                            }
                            entryText = if (entryText.isBlank()) snippet else "$entryText\n\n$snippet"
                        }
                    ) {
                        Text(
                            text = "Name the feeling (Lieberman, 2007)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            HabitAutomaticityAndCbtEngine.AFFECT_LABELS.forEach { opt ->
                                FilterChip(
                                    selected = selectedAffect?.id == opt.id,
                                    onClick = {
                                        selectedAffect = opt
                                        entryText = HabitAutomaticityAndCbtEngine.appendAffectLabelPrefix(entryText, opt)
                                    },
                                    label = { Text(opt.label, fontSize = 11.sp) }
                                )
                            }
                        }
                        selectedAffect?.let { affect ->
                            Text(
                                text = affect.regulationNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedTextField(
                            value = entryText,
                            onValueChange = { entryText = it },
                            label = { Text("What stood out today?") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (thoughtMatches.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "CBT Thought Pattern Check (Beck & Burns)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    thoughtMatches.take(2).forEach { match ->
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = "${match.name} (\"${match.matchedPhrase}\")",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = match.explanation,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "Socratic check: ${match.socraticQuestion}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            OutlinedButton(
                                                onClick = {
                                                    if (!entryText.contains(match.suggestedReframeSnippet)) {
                                                        entryText = if (entryText.isBlank()) {
                                                            match.suggestedReframeSnippet
                                                        } else {
                                                            "${entryText.trimEnd()}\n\n${match.suggestedReframeSnippet}"
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                            ) {
                                                Text("Insert Reframe", fontSize = 11.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        OutlinedTextField(
                            value = tagInput,
                            onValueChange = { tagInput = it },
                            label = { Text("Tags (comma separated)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onOpenBreathPacer, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Text("Breath Pacer", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(onClick = { onNavigate(SanctuaryRoute.URGE) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Text("Urge Surfing", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Button(
                            onClick = {
                                if (entryText.isNotBlank()) {
                                    val tags = tagInput.split(",").map { it.trim() }.filter { it.isNotBlank() }.map { if (it.startsWith("#")) it else "#$it" }
                                    viewModel.saveJournalEntry(entryText, mood, tags)
                                    entryText = ""
                                    selectedAffect = null
                                }
                            },
                            enabled = entryText.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text("Save Reflection (+20 XP, +2 coins)")
                        }
                    }
                }

                item {
                    SanctuarySectionCard(title = "PAST REFLECTIONS (${appState.jr.size})") {
                        if (appState.jr.isEmpty()) {
                            Text("No journal entries saved yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            appState.jr.take(10).forEach { j ->
                                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("${moods.getOrNull(j.m)?.second ?: "🙂"} ${moods.getOrNull(j.m)?.third ?: "Good"}", fontWeight = FontWeight.Bold)
                                            Text(j.d, style = MaterialTheme.typography.labelSmall)
                                        }
                                        Text(j.t, style = MaterialTheme.typography.bodySmall)
                                        if (!j.timeBlockingSessionDate.isNullOrBlank()) {
                                            OutlinedButton(
                                                onClick = { onNavigate(SanctuaryRoute.TIME_BLOCK) },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text("Open Time Block (${j.timeBlockingSessionDate})", fontSize = 11.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "reviews" -> {
                item {
                    val weeklyDue = remember(appState) { AnalyticsAndReviewEngine.isReviewDue(appState, "weekly") }
                    SanctuarySectionCard(title = "WEEKLY & MONTHLY SYNTHESIS WIZARD") {
                        Text(weeklyDue.title, fontWeight = FontWeight.SemiBold)
                        Text(weeklyDue.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (appState.pinLockEnabled && appState.lockReviews == true && !isUnlocked && appState.pinHash.isNotBlank()) {
                                        reviewPinGateFor = "weekly"
                                    } else {
                                        reviewWizardType = "weekly"
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Start Weekly Review", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            OutlinedButton(
                                onClick = {
                                    if (appState.pinLockEnabled && appState.lockReviews == true && !isUnlocked && appState.pinHash.isNotBlank()) {
                                        reviewPinGateFor = "monthly"
                                    } else {
                                        reviewWizardType = "monthly"
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Monthly Audit", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        }
                        HorizontalDivider()
                        val clipboard = LocalClipboardManager.current
                        Text("Past Reviews (${appState.weeklyReviews.size})", fontWeight = FontWeight.Bold)
                        appState.weeklyReviews.take(6).forEach { rev ->
                            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("${(rev.periodType ?: "weekly").uppercase()} • ${rev.weekStartDate} → ${rev.weekEndDate}", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        OutlinedButton(
                                            onClick = {
                                                val md = AnalyticsAndReviewEngine.generateReviewMarkdownExport(rev)
                                                clipboard.setText(AnnotatedString(md))
                                                viewModel.showToast("Copied review Markdown to clipboard")
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) { Text("Copy MD", fontSize = 11.sp) }
                                    }
                                    Text("Vitality: ${rev.vitalityRating ?: "-"}/5 • Wins: ${rev.winsText}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }

            "virtues" -> {
                val todayVirtues = appState.virtueRecords.orEmpty().firstOrNull { it.date == today }?.virtues.orEmpty()
                val marked = todayVirtues.values.count { it }
                item {
                    SanctuarySectionCard(title = "FRANKLIN 13-VIRTUE LEDGER ($marked/13 TODAY)") {
                        FRANKLIN_VIRTUES.forEach { v ->
                            val isOn = todayVirtues[v.key] == true
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .clickable { viewModel.toggleVirtue(v.key) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isOn) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, if (isOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(v.icon, fontSize = 20.sp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(v.name, fontWeight = FontWeight.Bold)
                                        Text(v.motto, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (isOn) Icon(Icons.Default.Check, contentDescription = "Practiced", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }

            "recall" -> {
                val prompts = appState.activeRecallPrompts.orEmpty()
                item {
                    SanctuarySectionCard(title = "ACTIVE RECALL REFLECTION PROMPTS (${prompts.size})") {
                        if (prompts.isEmpty()) {
                            Text("No active recall prompts loaded.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            val current = prompts[recallIdx % prompts.size]
                            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                Text(current.question, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth().padding(14.dp))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(onClick = { recallIdx = (recallIdx + 1) % prompts.size }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                    Text("Next Prompt", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Button(onClick = {
                                    entryText = "${current.question}\n\n"
                                    subTab = "journal"
                                }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                    Text("Answer in Journal", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            "kindness" -> {
                item {
                    SanctuarySectionCard(title = "KINDNESS & GOOD DEEDS") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = deedTarget == "others", onClick = { deedTarget = "others" }, label = { Text("For Others") }, modifier = Modifier.heightIn(min = 48.dp))
                            FilterChip(selected = deedTarget == "self", onClick = { deedTarget = "self" }, label = { Text("For Self") }, modifier = Modifier.heightIn(min = 48.dp))
                        }
                        OutlinedTextField(value = deedText, onValueChange = { deedText = it }, label = { Text("Describe the kind action...") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                if (deedText.isNotBlank()) {
                                    viewModel.logImpactOrGoodDeed(deedText, deedTarget)
                                    deedText = ""
                                }
                            },
                            enabled = deedText.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text("Record Good Deed (+15 XP)") }
                        appState.goodDeeds.take(6).forEach { gd ->
                            Text("• [${gd.d} • ${gd.target}] ${gd.text}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }

    if (reviewWizardType != null) {
        val type = reviewWizardType!!
        val summary = remember(appState, type) { AnalyticsAndReviewEngine.aggregateReviewPeriodData(appState, type) }
        ReviewWizardDialog(
            periodType = type,
            summary = summary,
            onDismiss = { reviewWizardType = null },
            onComplete = { wins, tags, notes, vitality, commits ->
                viewModel.submitReviewWizard(type, wins, tags, notes, vitality, commits)
                reviewWizardType = null
            }
        )
    }

    if (reviewPinGateFor != null) {
        Dialog(onDismissRequest = { reviewPinGateFor = null }) {
            PinLockGateScreen(
                title = "Unlock Review Synthesis",
                subtitle = "Enter PIN to access your protected reviews",
                storedHash = appState.pinHash,
                lockoutState = lockoutState,
                biometricEnabled = biometricEnabled,
                onAttemptPin = { viewModel.verifyPinWithRateLimit(it) },
                onUnlocked = {
                    val target = reviewPinGateFor
                    reviewPinGateFor = null
                    viewModel.markUnlocked()
                    reviewWizardType = target
                },
                onDismiss = { reviewPinGateFor = null }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReviewWizardDialog(
    periodType: String,
    summary: com.selfcarehero.nativeapp.domain.ReviewPeriodSummary,
    onDismiss: () -> Unit,
    onComplete: (wins: String, frictionTags: List<String>, frictionNotes: String, vitality: Int, commitments: String) -> Unit
) {
    var step by remember { mutableIntStateOf(1) }
    var wins by remember { mutableStateOf("") }
    var selectedTags by remember { mutableStateOf(listOf<String>()) }
    var frictionNotes by remember { mutableStateOf("") }
    var vitality by remember { mutableIntStateOf(4) }
    var commitments by remember { mutableStateOf("") }
    var showSystemPrompts by remember { mutableStateOf(false) }
    val frictionOptions = AnalyticsAndReviewEngine.FRICTION_TAG_OPTIONS

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "${periodType.replaceFirstChar { it.uppercase() }} Review (Step $step/4)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.semantics { heading() }
                )
                when (step) {
                    1 -> {
                        Text("Period: ${summary.startDate} → ${summary.endDate}", style = MaterialTheme.typography.bodySmall)
                        Text("• Focus Execution: ${summary.focusCompletionRate}% (${summary.focusMinutesCompleted}/${summary.focusMinutesPlanned}m)")
                        Text("• Habit Consistency: ${summary.habitConsistencyPercent}% (Best streak ${summary.bestHabitStreak}d)")
                        Text("• Workouts: ${summary.workoutSessionsCount} | Reading pages: ${summary.readingPagesCount}")
                        Text("• Avg Mood: ${summary.averageMoodScore}/4 • Intentional Screen: ${summary.intentionalScreenTimePercent}%")
                    }
                    2 -> {
                        OutlinedTextField(value = wins, onValueChange = { wins = it }, label = { Text("Top Wins & Breakthroughs") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        Text("Friction Tags", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            frictionOptions.forEach { t ->
                                val on = t in selectedTags
                                FilterChip(selected = on, onClick = { selectedTags = if (on) selectedTags - t else selectedTags + t }, label = { Text(t, fontSize = 11.sp) })
                            }
                        }
                        OutlinedButton(onClick = { showSystemPrompts = !showSystemPrompts }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Text(if (showSystemPrompts) "Hide Life System Prompts" else "Show Life System Reflection Prompts")
                        }
                        if (showSystemPrompts) {
                            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    LifeSystemEngine.getWeeklySystemReflectionQuestions().forEach { q ->
                                        Text("• $q", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                        OutlinedTextField(value = frictionNotes, onValueChange = { frictionNotes = it }, label = { Text("Friction Notes") }, modifier = Modifier.fillMaxWidth())
                    }
                    3 -> {
                        Text("Vitality Rating: $vitality / 5", fontWeight = FontWeight.Bold)
                        Slider(value = vitality.toFloat(), onValueChange = { vitality = it.roundToInt().coerceIn(1, 5) }, valueRange = 1f..5f, steps = 3)
                        OutlinedTextField(value = commitments, onValueChange = { commitments = it }, label = { Text("Next Period Commitments") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    }
                    else -> {
                        Text("Ready to seal your $periodType synthesis?", fontWeight = FontWeight.Bold)
                        Text("Completing this review awards +50 XP and +10 coins.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { if (step > 1) step-- else onDismiss() }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text(if (step > 1) "Back" else "Cancel")
                    }
                    Button(
                        onClick = {
                            if (step < 4) step++
                            else onComplete(wins.ifBlank { "Steady period progress" }, selectedTags, frictionNotes, vitality, commitments)
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text(if (step < 4) "Next" else "Seal & Earn") }
                }
            }
        }
    }
}
