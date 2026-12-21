package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.AffectLabelOption
import com.selfcarehero.nativeapp.domain.AnalyticsAndReviewEngine
import com.selfcarehero.nativeapp.domain.CloudAiHubEngine
import com.selfcarehero.nativeapp.domain.CloudProvidersCatalog
import com.selfcarehero.nativeapp.domain.CustomCloudModelEntry
import com.selfcarehero.nativeapp.domain.CustomCloudPlatformSpec
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.HabitAutomaticityAndCbtEngine
import com.selfcarehero.nativeapp.domain.JournalEntityLink
import com.selfcarehero.nativeapp.domain.JournalEntryType
import com.selfcarehero.nativeapp.domain.JournalFilterQuery
import com.selfcarehero.nativeapp.domain.JournalFolder
import com.selfcarehero.nativeapp.domain.JournalHubEngine
import com.selfcarehero.nativeapp.domain.JournalHubRecord
import com.selfcarehero.nativeapp.domain.JournalRewritePreview
import com.selfcarehero.nativeapp.R
import com.selfcarehero.nativeapp.domain.LifeSystemEngine
import com.selfcarehero.nativeapp.domain.SanctuaryDepthEngine
import com.selfcarehero.nativeapp.domain.ToolkitTab
import com.selfcarehero.nativeapp.domain.VirtueEngine
import com.selfcarehero.nativeapp.ui.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnDomainTabItem
import com.selfcarehero.nativeapp.ui.components.CairnDomainTabStrip
import com.selfcarehero.nativeapp.ui.components.CairnEditorialDivider
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSearchField
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSlider
import com.selfcarehero.nativeapp.ui.components.CairnStatPill
import com.selfcarehero.nativeapp.ui.components.CairnSubTabBar
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.components.CategoryIconTile
import com.selfcarehero.nativeapp.ui.components.CategoryTileSize
import com.selfcarehero.nativeapp.ui.components.PinLockGateScreen
import com.selfcarehero.nativeapp.ui.components.StrengthMirrorCard
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import kotlin.math.roundToInt

private data class RewriteDialogTarget(
    val entryId: String?,
    val fullBody: String,
    val selectionStart: Int,
    val selectionEnd: Int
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
    val style = LocalSanctuaryStyle.current
    val appState by viewModel.appState.collectAsState()
    val prefs by viewModel.prefs.collectAsState()
    val isUnlocked by viewModel.isUnlocked.collectAsState()
    val today = remember { DateTimeUtils.todayStr() }
    val lockoutState = com.selfcarehero.nativeapp.domain.PinLockoutState(
        failedAttempts = prefs.pinFailedAttempts,
        lockedUntilEpochMs = prefs.pinLockedUntilEpochMs
    )
    val biometricEnabled = appState.biometricUnlockEnabled == true || prefs.biometricUnlockEnabled

    if (appState.pinLockEnabled && appState.lockJournal && !isUnlocked) {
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

    val journalRecords by viewModel.journalRecords.collectAsState()
    val savedDraft by viewModel.journalDraft.collectAsState()
    val linkPrefill by viewModel.journalLinkPrefill.collectAsState()
    val cloudSession by viewModel.cloudAiSession.collectAsState()
    val cloudCatalog by viewModel.cloudCatalog.collectAsState()

    var subTab by rememberSaveable { mutableStateOf("journal") }
    var journalPane by rememberSaveable { mutableStateOf("write") } // write | entries
    var showEntityLinkPicker by rememberSaveable { mutableStateOf(false) }
    var editingEntryId by rememberSaveable { mutableStateOf<String?>(null) }
    var titleInput by rememberSaveable { mutableStateOf("") }
    var entryTypeId by rememberSaveable { mutableStateOf(JournalEntryType.DAILY_REFLECTION.id) }
    var mood by rememberSaveable { mutableIntStateOf(3) }
    var entryText by rememberSaveable { mutableStateOf("") }
    var bodyFieldValue by remember { mutableStateOf(TextFieldValue(entryText)) }
    fun setBodyText(next: String) {
        entryText = next
        bodyFieldValue = TextFieldValue(next, TextRange(next.length))
    }
    var tagInput by rememberSaveable { mutableStateOf("#focus, #peace") }
    var selectedLinks by remember { mutableStateOf<List<JournalEntityLink>>(emptyList()) }
    var entryError by remember { mutableStateOf<String?>(null) }
    var draftRestoredBanner by remember { mutableStateOf(false) }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFolder by rememberSaveable { mutableStateOf(JournalFolder.RECENT) }
    var moodFilter by rememberSaveable { mutableStateOf<Int?>(null) }
    var readerRecord by remember { mutableStateOf<JournalHubRecord?>(null) }
    var rewriteTarget by remember { mutableStateOf<RewriteDialogTarget?>(null) }
    var confirmPurgeId by remember { mutableStateOf<String?>(null) }

    var reviewWizardType by remember { mutableStateOf<String?>(null) }
    var reviewPinGateFor by remember { mutableStateOf<String?>(null) }

    var deedTarget by rememberSaveable { mutableStateOf("others") }
    var deedText by rememberSaveable { mutableStateOf("") }
    var recallIdx by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        val draft = savedDraft
        if (draft != null && entryText.isBlank() && (draft.text.isNotBlank() || draft.title.isNotBlank())) {
            titleInput = draft.title
            setBodyText(draft.text)
            mood = draft.mood
            entryTypeId = draft.entryType
            if (draft.tagsText.isNotBlank()) tagInput = draft.tagsText
            selectedLinks = draft.links
            draftRestoredBanner = true
        }
    }

    LaunchedEffect(linkPrefill) {
        val prefill = linkPrefill ?: return@LaunchedEffect
        subTab = "journal"
        entryTypeId = prefill.second
        if (titleInput.isBlank() && prefill.first.labelSnapshot.isNotBlank()) {
            titleInput = prefill.first.labelSnapshot
        }
        if (prefill.first.targetType == "virtue" && !tagInput.contains("#virtues", ignoreCase = true)) {
            tagInput = if (tagInput.isBlank()) "#virtues" else "$tagInput, #virtues"
        }
        if (selectedLinks.none { it.targetType == prefill.first.targetType && it.targetId == prefill.first.targetId }) {
            selectedLinks = selectedLinks + prefill.first
        }
        viewModel.clearJournalLinkPrefill()
    }

    LaunchedEffect(titleInput, entryText, mood, entryTypeId, tagInput, selectedLinks, editingEntryId) {
        if (editingEntryId != null) return@LaunchedEffect
        if (entryText.isBlank() && titleInput.isBlank()) return@LaunchedEffect
        delay(450)
        viewModel.saveJournalDraft(titleInput, entryText, mood, entryTypeId, tagInput, selectedLinks)
    }

    val moods = listOf(
        Triple(0, "😞", "Difficult"),
        Triple(1, "😕", "Low"),
        Triple(2, "😐", "Neutral"),
        Triple(3, "🙂", "Good"),
        Triple(4, "😄", "Great")
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(style.bg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(style.listSpacing)
    ) {
        item(key = "reflect-header") {
            val rosePal = style.categoryPalette("relationships")
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(style.cardCorner + 2.dp),
                color = style.surface,
                border = BorderStroke(1.dp, style.line),
                tonalElevation = 0.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(116.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.cairn_desk_journal),
                            contentDescription = "Open journal with pressed chamomile and lavender flowers beside a warm mug",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            style.surface.copy(alpha = 0.14f),
                                            style.surface.copy(alpha = 0.94f)
                                        )
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomStart)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CategoryIconTile(category = "rest", size = CategoryTileSize.MD)
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Reflect & Journal",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = style.displayFontFamily
                                    ),
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text,
                                    modifier = Modifier.semantics { heading() }
                                )
                                Text(
                                    text = "Private space for meaning-making, kindness, and calm clarity.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text2,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    val quickTools = listOf(
                        Triple("Self-Compassion", "relationships", CairnIcons.Heart) to { viewModel.openLifeToolkit(ToolkitTab.COMPASSION) },
                        Triple("Pocket Wins", "joy", CairnIcons.Sparkles) to { viewModel.openPocketWinsJar() },
                        Triple("Thought Reframe", "learning", CairnIcons.Brain) to { viewModel.openThoughtReframe() },
                        Triple("Evening Closure", "rest", CairnIcons.Moon) to { viewModel.openEveningShutdown() }
                    )
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(quickTools, key = { it.first.first }) { (meta, action) ->
                            val (label, catKey, iconVec) = meta
                            val pal = style.categoryPalette(catKey)
                            Surface(
                                shape = RoundedCornerShape(style.controlCorner),
                                color = pal.soft,
                                border = BorderStroke(1.dp, pal.border),
                                tonalElevation = 0.dp,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(style.controlCorner))
                                    .clickable(role = Role.Button, onClick = action)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = iconVec,
                                        contentDescription = null,
                                        tint = pal.main,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = pal.ink,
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
        item(key = "reflect-domain-tabs") {
            val reflectTabs = remember(journalRecords.size) {
                listOf(
                    CairnDomainTabItem("journal", "Journal", "rest", CairnIcons.BookOpen, journalRecords.size),
                    CairnDomainTabItem("reviews", "Reviews", "systems", CairnIcons.BarChart3),
                    CairnDomainTabItem("virtues", "Virtues", "relationships", CairnIcons.Scale),
                    CairnDomainTabItem("recall", "Recall Deck", "learning", CairnIcons.Brain),
                    CairnDomainTabItem("kindness", "Kindness", "joy", CairnIcons.Heart)
                )
            }
            CairnDomainTabStrip(
                items = reflectTabs,
                selectedValue = subTab,
                onSelect = { subTab = it }
            )
        }

        when (subTab) {
            "journal" -> {
                item(key = "journal-subtabs") {
                    val jSubTabs = remember(journalRecords.size, editingEntryId) {
                        listOf(
                            CairnDomainTabItem(
                                "write",
                                if (editingEntryId != null) "Editing" else "Write",
                                "rest",
                                CairnIcons.Edit3
                            ),
                            CairnDomainTabItem(
                                "entries",
                                "Entries",
                                "learning",
                                CairnIcons.BookOpen,
                                journalRecords.size
                            )
                        )
                    }
                    CairnSubTabBar(
                        items = jSubTabs,
                        selectedValue = journalPane,
                        onSelect = { journalPane = it }
                    )
                }

                item(key = "journal-pulse-strip") {
                    val weekCutoff = remember(today) { DateTimeUtils.addDays(today, -6) }
                    val activeEntries = remember(journalRecords) {
                        journalRecords.filter { it.metadata.deletedAtMs == null }
                    }
                    val last7Count = remember(activeEntries, weekCutoff) {
                        activeEntries.count { it.entry.d >= weekCutoff }
                    }
                    val avgMoodLabel = remember(activeEntries) {
                        if (activeEntries.isEmpty()) "—"
                        else {
                            val avg = activeEntries.map { it.entry.m.coerceIn(0, 4) }.average()
                            val moodIdx = avg.roundToInt().coerceIn(0, 4)
                            "${moods.getOrNull(moodIdx)?.second ?: "🙂"} ${"%.1f".format(java.util.Locale.US, avg)}/4"
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CairnStatPill(
                            label = "Reflections",
                            value = "${activeEntries.size}",
                            categoryKey = "rest",
                            icon = CairnIcons.BookOpen,
                            modifier = Modifier.weight(1f)
                        )
                        CairnStatPill(
                            label = "Last 7 Days",
                            value = "$last7Count",
                            categoryKey = "learning",
                            icon = CairnIcons.Calendar,
                            modifier = Modifier.weight(1f)
                        )
                        CairnStatPill(
                            label = "Mood Pulse",
                            value = avgMoodLabel,
                            categoryKey = "joy",
                            icon = CairnIcons.Smile,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (journalPane == "write") {
                    if (draftRestoredBanner) {
                        item(key = "journal-draft-banner") {
                            CairnCard(
                                color = style.categoryPalette("rest").soft,
                                borderColor = style.categoryPalette("rest").border
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Recovered unsaved draft from local storage.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = style.categoryPalette("rest").ink,
                                        modifier = Modifier.weight(1f)
                                    )
                                    CairnSecondaryButton(
                                        onClick = {
                                            viewModel.clearJournalDraft()
                                            titleInput = ""
                                            setBodyText("")
                                            selectedLinks = emptyList()
                                            draftRestoredBanner = false
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text("Discard", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }

                    item(key = "journal-mood-checkin") {
                        val moodPaletteKeys = remember {
                            listOf("relationships", "rest", "systems", "health", "joy")
                        }
                        SanctuarySectionCard(
                            title = "Daily Mood Check-In",
                            subtitle = "Private on-device pulse · stays in Reflect",
                            categoryKey = "joy",
                            icon = CairnIcons.Smile
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                moods.forEach { (lvl, em, lbl) ->
                                    val isMoodSelected = mood == lvl
                                    val mPal = style.categoryPalette(moodPaletteKeys.getOrElse(lvl) { "joy" })
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 60.dp)
                                            .clip(RoundedCornerShape(style.controlCorner))
                                            .clickable(role = Role.RadioButton) {
                                                mood = lvl
                                                viewModel.saveJournalEntry(
                                                    text = "Mood check-in: $lbl",
                                                    mood = lvl,
                                                    tags = listOf("#mood_checkin"),
                                                    entryType = JournalEntryType.QUICK_MOOD.id,
                                                    awardReward = false
                                                )
                                            }
                                            .semantics(mergeDescendants = true) {
                                                role = Role.RadioButton
                                                selected = isMoodSelected
                                                contentDescription = "Mood $lbl"
                                            },
                                        shape = RoundedCornerShape(style.controlCorner),
                                        color = if (isMoodSelected) mPal.soft else style.surfaceSunken,
                                        border = BorderStroke(
                                            if (isMoodSelected) 1.5.dp else 1.dp,
                                            if (isMoodSelected) mPal.main else mPal.border.copy(alpha = 0.55f)
                                        ),
                                        tonalElevation = 0.dp
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(em, fontSize = 20.sp)
                                            Text(
                                                text = lbl,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (isMoodSelected) FontWeight.SemiBold else FontWeight.Medium,
                                                color = if (isMoodSelected) mPal.ink else style.text2,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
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
                    val linkCandidates = remember(appState, today) {
                        val focusVirtue = VirtueEngine.getWeeklyFocusVirtue(today).virtue
                        buildList {
                            add(JournalEntityLink("virtue", focusVirtue.key, "Virtue: ${focusVirtue.name}"))
                            appState.becomingPathways.orEmpty().filter { it.status == "active" }.forEach { bp ->
                                add(JournalEntityLink("becoming", bp.id, "Becoming: ${bp.domainName}"))
                            }
                            appState.courses.orEmpty().forEach {
                                add(JournalEntityLink("course", it.id, "Course: ${it.title}"))
                            }
                            appState.bookResources.forEach {
                                add(JournalEntityLink("book", it.id, "Book: ${it.title}"))
                            }
                            appState.videoResources.forEach {
                                add(JournalEntityLink("video", it.id, "Video: ${it.title}"))
                            }
                            appState.connectedGoals.orEmpty().forEach {
                                add(JournalEntityLink("goal", it.id, "Goal: ${it.title}"))
                            }
                            appState.connectedDomains.orEmpty().forEach {
                                add(JournalEntityLink("domain", it.id, "Domain: ${it.name}"))
                            }
                            appState.explorationItems.orEmpty().take(4).forEach {
                                add(JournalEntityLink("exploration", it.id, "Explore: ${it.title}"))
                            }
                            appState.learnedItems.orEmpty().take(4).forEach {
                                add(JournalEntityLink("lesson", it.id, "Lesson: ${it.title}"))
                            }
                            appState.roadmapGoals.take(4).forEach {
                                add(JournalEntityLink("roadmap", it.id, "Roadmap: ${it.title}"))
                            }
                            appState.measurableTargets.filter { it.status == "active" }.take(4).forEach {
                                add(JournalEntityLink("target", it.id, "Target: ${it.title}"))
                            }
                            appState.workoutSessions.take(3).forEach {
                                add(JournalEntityLink("workout", it.id, "Workout: ${it.routineName}"))
                            }
                            appState.nodes.take(6).forEach {
                                add(JournalEntityLink("habit", it.id, "Habit: ${it.n}"))
                            }
                            appState.fieldbookGuides.orEmpty().filter { !it.archived }.take(8).forEach {
                                add(JournalEntityLink("fieldbook", it.id, "Fieldbook: ${it.title}"))
                            }
                        }
                    }

                    SanctuarySectionCard(
                        title = if (editingEntryId != null) "Edit Journal Entry" else "Journal Editor",
                        subtitle = "Tag, link to practices, and capture calm insights",
                        categoryKey = "rest",
                        icon = CairnIcons.Edit3,
                        actionLabel = "Gather Highlights",
                        onAction = {
                            val digest = viewModel.buildEveningReflectionDigest()
                            entryText = if (entryText.isBlank()) digest else "$entryText\n\n$digest"
                            bodyFieldValue = TextFieldValue(entryText, TextRange(entryText.length))
                            entryError = null
                        }
                    ) {
                        Text(
                            text = "Entry Format",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            JournalEntryType.entries.forEach { t ->
                                CairnSelectChip(
                                    label = t.label,
                                    selected = entryTypeId == t.id,
                                    onClick = { entryTypeId = t.id },
                                    categoryKey = "rest",
                                    modifier = Modifier.semantics {
                                        role = Role.Tab
                                        selected = entryTypeId == t.id
                                    }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = titleInput,
                            onValueChange = { titleInput = it },
                            label = { Text("Title (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Name the Feeling",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = style.categoryPalette("relationships").ink
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HabitAutomaticityAndCbtEngine.AFFECT_LABELS.forEach { opt ->
                                CairnSelectChip(
                                    label = opt.label,
                                    selected = selectedAffect?.id == opt.id,
                                    onClick = {
                                        selectedAffect = opt
                                        setBodyText(HabitAutomaticityAndCbtEngine.appendAffectLabelPrefix(entryText, opt))
                                        entryError = null
                                    },
                                    categoryKey = "relationships"
                                )
                            }
                        }
                        selectedAffect?.let { affect ->
                            CairnSunkenBox {
                                Text(
                                    text = affect.regulationNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text2
                                )
                            }
                        }
                        OutlinedTextField(
                            value = bodyFieldValue,
                            onValueChange = { tfv ->
                                bodyFieldValue = tfv
                                entryText = tfv.text
                                if (entryError != null) entryError = null
                            },
                            label = { Text("What stood out today?") },
                            isError = entryError != null,
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        val selMin = bodyFieldValue.selection.min.coerceIn(0, bodyFieldValue.text.length)
                        val selMax = bodyFieldValue.selection.max.coerceIn(selMin, bodyFieldValue.text.length)
                        val hasSelection = selMax > selMin && bodyFieldValue.text.substring(selMin, selMax).isNotBlank()
                        val editingOriginalBody = editingEntryId?.let { editId ->
                            journalRecords.firstOrNull { it.entry.id == editId }?.metadata?.rewriteOriginalBody
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CairnSecondaryButton(
                                onClick = {
                                    rewriteTarget = RewriteDialogTarget(
                                        entryId = editingEntryId,
                                        fullBody = bodyFieldValue.text,
                                        selectionStart = selMin,
                                        selectionEnd = selMax
                                    )
                                },
                                enabled = hasSelection,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (hasSelection) "AI Rewrite Selection (${selMax - selMin}ch)" else "Highlight Text for AI Rewrite",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            editingEntryId?.let { activeEditingId ->
                                if (!editingOriginalBody.isNullOrBlank()) {
                                    CairnSecondaryButton(
                                        onClick = {
                                            val restored = viewModel.restoreJournalPreRewriteOriginal(activeEditingId)
                                            if (restored != null) setBodyText(restored)
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Text("Restore Original", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                        entryError?.let { errMsg ->
                            Text(
                                text = errMsg,
                                color = style.danger,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        if (thoughtMatches.isNotEmpty()) {
                            val learningPal = style.categoryPalette("learning")
                            CairnSunkenBox(borderColor = learningPal.border) {
                                CairnSectionTitle(
                                    title = "Thought Pattern Check",
                                    categoryKey = "learning",
                                    icon = CairnIcons.Brain
                                )
                                thoughtMatches.take(2).forEach { match ->
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "${match.name} (\"${match.matchedPhrase}\")",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = style.text
                                        )
                                        Text(
                                            text = match.explanation,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = style.text2
                                        )
                                        Text(
                                            text = "Socratic check: ${match.socraticQuestion}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = style.emberText
                                        )
                                        CairnSecondaryButton(
                                            onClick = {
                                                if (!entryText.contains(match.suggestedReframeSnippet)) {
                                                    val updated = if (entryText.isBlank()) {
                                                        match.suggestedReframeSnippet
                                                    } else {
                                                        "${entryText.trimEnd()}\n\n${match.suggestedReframeSnippet}"
                                                    }
                                                    setBodyText(updated)
                                                }
                                            },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text("Insert Reframe", style = MaterialTheme.typography.labelMedium)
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

                        if (linkCandidates.isNotEmpty() || selectedLinks.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(style.controlCorner),
                                color = style.surfaceSunken,
                                border = BorderStroke(1.dp, style.line),
                                tonalElevation = 0.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(style.controlCorner))
                                    .clickable { showEntityLinkPicker = !showEntityLinkPicker }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (selectedLinks.isEmpty()) {
                                            "Attach Link (Fieldbook, System, Book, Goal)"
                                        } else {
                                            "${selectedLinks.size} attached: ${selectedLinks.joinToString { it.labelSnapshot }}"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selectedLinks.isNotEmpty()) style.categoryPalette("learning").ink else style.text2,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                                    )
                                    Icon(
                                        imageVector = if (showEntityLinkPicker) CairnIcons.ChevronUp else CairnIcons.ChevronDown,
                                        contentDescription = if (showEntityLinkPicker) "Hide link picker" else "Show link picker",
                                        tint = style.text2,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            if (showEntityLinkPicker) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val displayedCandidates = (selectedLinks + linkCandidates)
                                        .distinctBy { "${it.targetType}:${it.targetId}" }
                                        .take(18)
                                    displayedCandidates.forEach { cand ->
                                        val isLinked = selectedLinks.any { it.targetType == cand.targetType && it.targetId == cand.targetId }
                                        CairnSelectChip(
                                            label = cand.labelSnapshot,
                                            selected = isLinked,
                                            onClick = {
                                                selectedLinks = if (isLinked) {
                                                    selectedLinks.filterNot { it.targetType == cand.targetType && it.targetId == cand.targetId }
                                                } else {
                                                    selectedLinks + cand
                                                }
                                            },
                                            categoryKey = "learning"
                                        )
                                    }
                                }
                            }
                        }

                        if (selectedLinks.any { it.targetType == "becoming" }) {
                            val restPal = style.categoryPalette("rest")
                            CairnSunkenBox(borderColor = restPal.border) {
                                CairnSectionTitle(
                                    title = "Private Becoming Prompts",
                                    subtitle = "Stays strictly private inside Reflect",
                                    categoryKey = "rest",
                                    icon = CairnIcons.Lock
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        "Context & cue" to "Context & cue: ",
                                        "Small action taken" to "Action I took: ",
                                        "What I noticed" to "What felt lighter or harder: "
                                    ).forEach { (chipLabel, prefix) ->
                                        CairnSecondaryButton(
                                            onClick = {
                                                val nextText = if (entryText.isBlank()) prefix else "$entryText\n$prefix"
                                                setBodyText(nextText)
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("+ $chipLabel", style = MaterialTheme.typography.labelSmall) }
                                    }
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CairnSecondaryButton(
                                onClick = onOpenBreathPacer,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(CairnIcons.Wind, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Breath Pacer", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            CairnSecondaryButton(
                                onClick = { onNavigate(SanctuaryRoute.URGE) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(CairnIcons.Waves, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Urge Surfing", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (editingEntryId != null) {
                                CairnSecondaryButton(
                                    onClick = {
                                        editingEntryId = null
                                        titleInput = ""
                                        setBodyText("")
                                        selectedLinks = emptyList()
                                        entryError = null
                                    },
                                    modifier = Modifier.weight(0.9f)
                                ) {
                                    Text("Cancel Edit")
                                }
                            }
                            CairnPrimaryButton(
                                onClick = {
                                    val check = JournalHubEngine.validateJournalEntry(entryText, mood, titleInput)
                                    if (!check.ok) {
                                        entryError = check.error
                                    } else {
                                        val tags = tagInput.split(",").map { it.trim() }.filter { it.isNotBlank() }
                                        val currentEditId = editingEntryId
                                        if (currentEditId != null) {
                                            viewModel.updateJournalEntryContent(
                                                entryId = currentEditId,
                                                title = titleInput,
                                                text = entryText,
                                                mood = mood,
                                                entryType = entryTypeId,
                                                tags = tags,
                                                links = selectedLinks
                                            )
                                            editingEntryId = null
                                        } else {
                                        viewModel.saveJournalEntry(
                                            text = entryText,
                                            mood = mood,
                                            tags = tags,
                                            title = titleInput,
                                            entryType = entryTypeId,
                                            links = selectedLinks,
                                            awardReward = true
                                        )
                                    }
                                    titleInput = ""
                                    setBodyText("")
                                    selectedLinks = emptyList()
                                    selectedAffect = null
                                    draftRestoredBanner = false
                                    entryError = null
                                    journalPane = "entries"
                                }
                            },
                            modifier = Modifier.weight(1.4f)
                        ) {
                            Text(if (editingEntryId != null) "Save Changes" else "Save Reflection (+20 XP, +2 coins)")
                        }
                    }
                }
                }
                } else {
                item(key = "journal-entries-list") {
                    val filteredRecords = remember(journalRecords, searchQuery, selectedFolder, moodFilter) {
                        JournalHubEngine.filterJournalRecords(
                            journalRecords,
                            JournalFilterQuery(
                                query = searchQuery,
                                folder = selectedFolder,
                                moodFilter = moodFilter
                            )
                        )
                    }

                    SanctuarySectionCard(
                        title = "Journal Entries (${filteredRecords.size}/${journalRecords.size})",
                        subtitle = "Search, filter, or revisit your private reflections",
                        categoryKey = "rest",
                        icon = CairnIcons.BookOpen,
                        actionLabel = "+ Write",
                        onAction = { journalPane = "write" }
                    ) {
                        CairnSearchField(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            placeholder = "Search reflections, tags, or links"
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            JournalFolder.entries.forEach { folder ->
                                CairnSelectChip(
                                    label = folder.label,
                                    selected = selectedFolder == folder,
                                    onClick = { selectedFolder = folder },
                                    categoryKey = "rest"
                                )
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val filterPals = listOf("relationships", "rest", "systems", "health", "joy")
                            moods.forEach { (lvl, em, lbl) ->
                                CairnSelectChip(
                                    label = "$em $lbl",
                                    selected = moodFilter == lvl,
                                    onClick = { moodFilter = if (moodFilter == lvl) null else lvl },
                                    categoryKey = filterPals.getOrElse(lvl) { "joy" }
                                )
                            }
                            if (searchQuery.isNotBlank() || moodFilter != null || selectedFolder != JournalFolder.RECENT) {
                                CairnSecondaryButton(
                                    onClick = {
                                        searchQuery = ""
                                        moodFilter = null
                                        selectedFolder = JournalFolder.RECENT
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text("Clear Filters", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }

                        if (filteredRecords.isEmpty()) {
                            Text(
                                text = "No reflections match the current folder or filters.",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2
                            )
                        } else {
                            filteredRecords.forEach { rec ->
                                val j = rec.entry
                                val meta = rec.metadata
                                CairnSunkenBox {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = buildString {
                                                append("${moods.getOrNull(j.m)?.second ?: "🙂"} ")
                                                append(meta.title.ifBlank { moods.getOrNull(j.m)?.third ?: "Reflection" })
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = style.text,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = j.d,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = CairnMonoFamily,
                                            color = style.text3
                                        )
                                    }
                                    CairnTagBadge(text = JournalEntryType.fromId(meta.entryType).label)
                                    if (!meta.rewriteOriginalBody.isNullOrBlank()) {
                                        CairnTagBadge(
                                            text = "AI Rewrite · ${meta.rewriteProviderLabel ?: "Cloud AI"}",
                                            isEmber = true
                                        )
                                    }
                                    Text(
                                        text = j.t,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = style.text2,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (j.g.isNotEmpty()) {
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            j.g.forEach { tag -> CairnTagBadge(text = tag) }
                                        }
                                    }
                                    if (meta.links.isNotEmpty()) {
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            meta.links.forEach { lnk ->
                                                val resolved = JournalHubEngine.resolveLinkLabel(lnk, appState)
                                                CairnSecondaryButton(
                                                    onClick = {
                                                        if (resolved.exists) {
                                                            when (lnk.targetType) {
                                                                "book", "video", "course" -> {
                                                                    viewModel.selectGrowthHub(GrowthHub.LIBRARY)
                                                                    onNavigate(SanctuaryRoute.GROWTH)
                                                                }
                                                                "goal" -> {
                                                                    viewModel.selectGrowthHub(GrowthHub.COMPOUNDING)
                                                                    onNavigate(SanctuaryRoute.GROWTH)
                                                                }
                                                                "domain" -> {
                                                                    viewModel.selectGrowthHub(GrowthHub.STUDIO)
                                                                    onNavigate(SanctuaryRoute.GROWTH)
                                                                }
                                                                "becoming" -> {
                                                                    viewModel.openBecomingPathway(lnk.targetId)
                                                                    onNavigate(SanctuaryRoute.GROWTH)
                                                                }
                                                                "habit" -> {
                                                                    viewModel.selectGrowthHub(GrowthHub.DOMAINS)
                                                                    onNavigate(SanctuaryRoute.GROWTH)
                                                                }
                                                                "virtue" -> {
                                                                    viewModel.selectGrowthHub(GrowthHub.VIRTUES)
                                                                    onNavigate(SanctuaryRoute.GROWTH)
                                                                }
                                                                "exploration" -> {
                                                                    viewModel.selectGrowthHub(GrowthHub.EXPLORATION)
                                                                    onNavigate(SanctuaryRoute.GROWTH)
                                                                }
                                                                "lesson" -> {
                                                                    viewModel.selectGrowthHub(GrowthHub.THINGS_LEARNED)
                                                                    onNavigate(SanctuaryRoute.GROWTH)
                                                                }
                                                                "roadmap" -> {
                                                                    viewModel.selectGrowthHub(GrowthHub.ROADMAP)
                                                                    onNavigate(SanctuaryRoute.GROWTH)
                                                                }
                                                                "target" -> {
                                                                    viewModel.openProgressionLabTab("targets")
                                                                    onNavigate(SanctuaryRoute.GROWTH)
                                                                }
                                                                "workout" -> {
                                                                    viewModel.selectGrowthHub(GrowthHub.BODY)
                                                                    onNavigate(SanctuaryRoute.GROWTH)
                                                                }
                                                                "fieldbook" -> viewModel.openFieldbook(lnk.targetId)
                                                                "timeblock" -> onNavigate(SanctuaryRoute.TIME_BLOCK)
                                                            }
                                                        }
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                                ) {
                                                    Text(resolved.resolvedLabel, style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        }
                                    }
                                    if (!j.timeBlockingSessionDate.isNullOrBlank()) {
                                        CairnSecondaryButton(
                                            onClick = { onNavigate(SanctuaryRoute.TIME_BLOCK) }
                                        ) {
                                            Text(
                                                "Open Time Block (${j.timeBlockingSessionDate})",
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        CairnSecondaryButton(
                                            onClick = { readerRecord = rec },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                        ) { Text("Read", style = MaterialTheme.typography.labelSmall) }
                                        if (meta.deletedAtMs == null) {
                                            CairnSecondaryButton(
                                                onClick = {
                                                    editingEntryId = j.id
                                                    titleInput = meta.title
                                                    setBodyText(j.t)
                                                    mood = j.m
                                                    entryTypeId = meta.entryType
                                                    tagInput = j.g.joinToString(", ")
                                                    selectedLinks = meta.links
                                                    entryError = null
                                                    journalPane = "write"
                                                },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) { Text("Edit", style = MaterialTheme.typography.labelSmall) }
                                            if (!meta.rewriteOriginalBody.isNullOrBlank()) {
                                                CairnSecondaryButton(
                                                    onClick = {
                                                        val restored = viewModel.restoreJournalPreRewriteOriginal(j.id)
                                                        if (editingEntryId == j.id && restored != null) setBodyText(restored)
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                                ) { Text("Undo Rewrite", style = MaterialTheme.typography.labelSmall) }
                                            }
                                            CairnSecondaryButton(
                                                onClick = { viewModel.setJournalArchived(j.id, !meta.archived) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) { Text(if (meta.archived) "Unarchive" else "Archive", style = MaterialTheme.typography.labelSmall) }
                                            CairnSecondaryButton(
                                                onClick = { viewModel.moveJournalToTrash(j.id) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) { Text("Trash", style = MaterialTheme.typography.labelSmall) }
                                        } else {
                                            CairnSecondaryButton(
                                                onClick = { viewModel.restoreJournalFromTrash(j.id) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) { Text("Restore", style = MaterialTheme.typography.labelSmall) }
                                            CairnSecondaryButton(
                                                onClick = { confirmPurgeId = j.id },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) { Text("Delete Forever", color = style.danger, style = MaterialTheme.typography.labelSmall) }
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
                    SanctuarySectionCard(
                        title = "Weekly & Monthly Review",
                        subtitle = "Guided checkpoints for wins, friction, and focus",
                        categoryKey = "systems",
                        icon = CairnIcons.BarChart3
                    ) {
                        Text(
                            weeklyDue.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        Text(
                            weeklyDue.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CairnPrimaryButton(
                                onClick = {
                                    if (appState.pinLockEnabled && appState.lockReviews == true && !isUnlocked) {
                                        reviewPinGateFor = "weekly"
                                    } else {
                                        reviewWizardType = "weekly"
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Weekly Review", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            CairnSecondaryButton(
                                onClick = {
                                    if (appState.pinLockEnabled && appState.lockReviews == true && !isUnlocked) {
                                        reviewPinGateFor = "monthly"
                                    } else {
                                        reviewWizardType = "monthly"
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Monthly Audit", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        }
                        CairnEditorialDivider()
                        val clipboard = LocalClipboardManager.current
                        Text(
                            "Past Reviews (${appState.weeklyReviews.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        appState.weeklyReviews.take(6).forEach { rev ->
                            CairnSunkenBox {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${(rev.periodType ?: "weekly").uppercase()} • ${rev.weekStartDate} → ${rev.weekEndDate}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = CairnMonoFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text,
                                        modifier = Modifier.weight(1f)
                                    )
                                    CairnSecondaryButton(
                                        onClick = {
                                            val md = AnalyticsAndReviewEngine.generateReviewMarkdownExport(rev)
                                            clipboard.setText(AnnotatedString(md))
                                            viewModel.showToast("Copied review Markdown to clipboard")
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(CairnIcons.Copy, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Copy MD", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                Text(
                                    text = "Vitality: ${rev.vitalityRating ?: "-"}/5 • Wins: ${rev.winsText}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text2
                                )
                            }
                        }
                    }
                }
            }

            "virtues" -> {
                item {
                    FranklinVirtuesHubSection(
                        appState = appState,
                        today = today,
                        viewModel = viewModel,
                        onNavigate = onNavigate
                    )
                }
            }

            "recall" -> {
                val prompts = appState.activeRecallPrompts.orEmpty()
                item {
                    SanctuarySectionCard(
                        title = "Active Recall Prompts (${prompts.size})",
                        subtitle = "Reflective questions surfaced from your study notes",
                        categoryKey = "learning",
                        icon = CairnIcons.Brain
                    ) {
                        if (prompts.isEmpty()) {
                            Text(
                                "No active recall prompts loaded.",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2
                            )
                        } else {
                            val current = prompts[recallIdx % prompts.size]
                            CairnSunkenBox(borderColor = style.categoryPalette("learning").border) {
                                Text(
                                    text = current.question,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                CairnSecondaryButton(
                                    onClick = { recallIdx = (recallIdx + 1) % prompts.size },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Next Prompt", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                CairnPrimaryButton(
                                    onClick = {
                                        setBodyText("${current.question}\n\n")
                                        subTab = "journal"
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Answer in Journal", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            "kindness" -> {
                item {
                    SanctuarySectionCard(
                        title = "Kindness & Good Deeds",
                        subtitle = "Quiet generosity for others and gentle care for yourself",
                        categoryKey = "relationships",
                        icon = CairnIcons.Heart
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CairnSelectChip(
                                label = "For Others",
                                selected = deedTarget == "others",
                                onClick = { deedTarget = "others" },
                                categoryKey = "relationships"
                            )
                            CairnSelectChip(
                                label = "For Self",
                                selected = deedTarget == "self",
                                onClick = { deedTarget = "self" },
                                categoryKey = "joy"
                            )
                        }
                        OutlinedTextField(
                            value = deedText,
                            onValueChange = { deedText = it },
                            label = { Text("Describe the kind action...") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        CairnPrimaryButton(
                            onClick = {
                                if (deedText.isNotBlank()) {
                                    viewModel.logImpactOrGoodDeed(deedText, deedTarget)
                                    deedText = ""
                                }
                            },
                            enabled = deedText.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Record Good Deed (+15 XP)") }
                        appState.goodDeeds.take(6).forEach { gd ->
                            CairnSunkenBox {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CairnTagBadge(text = gd.target.uppercase(), isEmber = gd.target == "self")
                                    Text(
                                        text = gd.d,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = CairnMonoFamily,
                                        color = style.text3
                                    )
                                }
                                Text(gd.text, style = MaterialTheme.typography.bodySmall, color = style.text)
                            }
                        }
                    }
                }
                item {
                    val strengths = remember(appState) { SanctuaryDepthEngine.computeStrengthMirror(appState) }
                    StrengthMirrorCard(strengths = strengths)
                }
            }
        }
    }

    reviewWizardType?.let { type ->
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
            Column(modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState())) {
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

    readerRecord?.let { initialReader ->
        val currentId = initialReader.entry.id
        val rec = journalRecords.firstOrNull { it.entry.id == currentId } ?: initialReader
        var readerFieldValue by remember(rec.entry.id, rec.entry.t) {
            mutableStateOf(TextFieldValue(rec.entry.t))
        }
        val rSelMin = readerFieldValue.selection.min.coerceIn(0, readerFieldValue.text.length)
        val rSelMax = readerFieldValue.selection.max.coerceIn(rSelMin, readerFieldValue.text.length)
        val hasReaderSelection = rSelMax > rSelMin && readerFieldValue.text.substring(rSelMin, rSelMax).isNotBlank()

        Dialog(onDismissRequest = { readerRecord = null }) {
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
                        text = rec.metadata.title.ifBlank { "Journal Entry" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "${rec.entry.d} • ${JournalEntryType.fromId(rec.metadata.entryType).label}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = CairnMonoFamily,
                        color = style.text2
                    )
                    OutlinedTextField(
                        value = readerFieldValue,
                        onValueChange = { next ->
                            readerFieldValue = next.copy(text = rec.entry.t)
                        },
                        readOnly = true,
                        label = { Text("Select any passage to AI rewrite") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (rec.entry.g.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            rec.entry.g.forEach { t -> CairnTagBadge(text = t) }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CairnSecondaryButton(
                            onClick = {
                                rewriteTarget = RewriteDialogTarget(
                                    entryId = rec.entry.id,
                                    fullBody = rec.entry.t,
                                    selectionStart = rSelMin,
                                    selectionEnd = rSelMax
                                )
                            },
                            enabled = hasReaderSelection,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (hasReaderSelection) "AI Rewrite Selection" else "Select Text to Rewrite",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!rec.metadata.rewriteOriginalBody.isNullOrBlank()) {
                            CairnSecondaryButton(
                                onClick = {
                                    val restored = viewModel.restoreJournalPreRewriteOriginal(rec.entry.id)
                                    if (editingEntryId == rec.entry.id && restored != null) setBodyText(restored)
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Text("Restore Original", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    CairnPrimaryButton(
                        onClick = { readerRecord = null },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Close Reader") }
                }
            }
        }
    }

    rewriteTarget?.let { target ->
        JournalSelectionRewriteDialog(
            target = target,
            gatewayBaseUrl = cloudSession.gatewayBaseUrl,
            initialCatalog = cloudCatalog,
            customPlatforms = cloudSession.customPlatforms,
            customModels = cloudSession.customModels,
            initialProviderId = cloudSession.selectedProviderId,
            initialModelId = cloudSession.selectedModelId,
            appState = appState,
            onDismiss = { rewriteTarget = null },
            onApproveApply = { preview ->
                if (preview.entryId != null) {
                    viewModel.applyApprovedJournalSelectionRewrite(preview)
                } else {
                    viewModel.showToast("Applied rewrite to current journal draft selection")
                }
                if (editingEntryId == preview.entryId) {
                    setBodyText(preview.mergedFullBody)
                }
                rewriteTarget = null
            }
        )
    }

    confirmPurgeId?.let { targetId ->
        Dialog(onDismissRequest = { confirmPurgeId = null }) {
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
                        text = "Delete Entry Permanently?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "This permanently removes the reflection from this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(
                            onClick = { confirmPurgeId = null },
                            modifier = Modifier.weight(1f)
                        ) { Text("Cancel") }
                        CairnPrimaryButton(
                            onClick = {
                                viewModel.purgeJournalEntry(targetId)
                                confirmPurgeId = null
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Delete") }
                    }
                }
            }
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
    val style = LocalSanctuaryStyle.current
    var step by remember { mutableIntStateOf(1) }
    var wins by remember { mutableStateOf("") }
    var selectedTags by remember { mutableStateOf(listOf<String>()) }
    var frictionNotes by remember { mutableStateOf("") }
    var vitality by remember { mutableIntStateOf(4) }
    var commitments by remember { mutableStateOf("") }
    var showSystemPrompts by remember { mutableStateOf(false) }
    val frictionOptions = AnalyticsAndReviewEngine.FRICTION_TAG_OPTIONS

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
                Text(
                    text = "${periodType.replaceFirstChar { it.uppercase() }} Review (Step $step/4)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                when (step) {
                    1 -> {
                        CairnSunkenBox {
                            Text(
                                "Period: ${summary.startDate} → ${summary.endDate}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = CairnMonoFamily,
                                color = style.text2
                            )
                            Text("• Focus Execution: ${summary.focusCompletionRate}% (${summary.focusMinutesCompleted}/${summary.focusMinutesPlanned}m)", style = MaterialTheme.typography.bodySmall, color = style.text)
                            Text("• Habit Consistency: ${summary.habitConsistencyPercent}% (Best streak ${summary.bestHabitStreak}d)", style = MaterialTheme.typography.bodySmall, color = style.text)
                            Text("• Workouts: ${summary.workoutSessionsCount} | Reading pages: ${summary.readingPagesCount}", style = MaterialTheme.typography.bodySmall, color = style.text)
                            Text("• Avg Mood: ${summary.averageMoodScore}/4 • Intentional Screen: ${summary.intentionalScreenTimePercent}%", style = MaterialTheme.typography.bodySmall, color = style.text)
                        }
                    }
                    2 -> {
                        OutlinedTextField(
                            value = wins,
                            onValueChange = { wins = it },
                            label = { Text("Top Wins & Breakthroughs") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Friction Tags",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            frictionOptions.forEach { t ->
                                val on = t in selectedTags
                                CairnSelectChip(
                                    label = t,
                                    selected = on,
                                    onClick = { selectedTags = if (on) selectedTags - t else selectedTags + t },
                                    isEmberHighlight = true
                                )
                            }
                        }
                        CairnSecondaryButton(
                            onClick = { showSystemPrompts = !showSystemPrompts },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (showSystemPrompts) "Hide Life System Prompts" else "Show Life System Reflection Prompts")
                        }
                        if (showSystemPrompts) {
                            CairnSunkenBox {
                                LifeSystemEngine.getWeeklySystemReflectionQuestions().forEach { q ->
                                    Text("• $q", style = MaterialTheme.typography.bodySmall, color = style.text2)
                                }
                            }
                        }
                        OutlinedTextField(
                            value = frictionNotes,
                            onValueChange = { frictionNotes = it },
                            label = { Text("Friction Notes") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    3 -> {
                        Text(
                            "Vitality Rating: $vitality / 5",
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = CairnMonoFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        CairnSlider(
                            value = vitality.toFloat(),
                            onValueChange = { vitality = it.roundToInt().coerceIn(1, 5) },
                            valueRange = 1f..5f,
                            steps = 3
                        )
                        OutlinedTextField(
                            value = commitments,
                            onValueChange = { commitments = it },
                            label = { Text("Next Period Commitments") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    else -> {
                        Text(
                            "Ready to seal your $periodType synthesis?",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        Text(
                            "Completing this review awards +50 XP and +10 coins.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.emberText
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CairnSecondaryButton(
                        onClick = { if (step > 1) step-- else onDismiss() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (step > 1) "Back" else "Cancel")
                    }
                    CairnPrimaryButton(
                        onClick = {
                            if (step < 4) step++
                            else onComplete(wins.ifBlank { "Steady period progress" }, selectedTags, frictionNotes, vitality, commitments)
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text(if (step < 4) "Next" else "Seal & Earn") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun JournalSelectionRewriteDialog(
    target: RewriteDialogTarget,
    gatewayBaseUrl: String,
    initialCatalog: CloudProvidersCatalog,
    customPlatforms: List<CustomCloudPlatformSpec>,
    customModels: List<CustomCloudModelEntry>,
    initialProviderId: String,
    initialModelId: String,
    appState: com.selfcarehero.nativeapp.domain.AppState,
    onDismiss: () -> Unit,
    onApproveApply: (JournalRewritePreview) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val scope = rememberCoroutineScope()
    var baseCatalog by remember { mutableStateOf(initialCatalog) }
    var selectedProviderId by remember { mutableStateOf(initialProviderId) }
    var selectedModelId by remember { mutableStateOf(initialModelId) }
    var instruction by remember { mutableStateOf("Clarify tone gently while keeping my authentic voice and exact meaning.") }
    var customRedactionRaw by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var preview by remember { mutableStateOf<JournalRewritePreview?>(null) }

    val catalog = remember(baseCatalog, customPlatforms, customModels) {
        CloudAiHubEngine.mergeCatalogWithCustomRegistry(baseCatalog, customPlatforms, customModels)
    }

    val safeStart = target.selectionStart.coerceIn(0, target.fullBody.length)
    val safeEnd = target.selectionEnd.coerceIn(safeStart, target.fullBody.length)
    val rawSelection = target.fullBody.substring(safeStart, safeEnd)
    val customList = customRedactionRaw.split(",").map { it.trim() }.filter { it.length >= 2 }
    val redacted = remember(rawSelection, customList) {
        CloudAiHubEngine.redactSensitiveText(rawSelection, customList)
    }

    LaunchedEffect(gatewayBaseUrl) {
        if (gatewayBaseUrl.isNotBlank() && CloudAiHubEngine.isSafeServerBaseUrl(gatewayBaseUrl)) {
            val fetched = withContext(Dispatchers.IO) {
                CloudAiHubEngine.fetchRemoteProvidersCatalog(gatewayBaseUrl)
            }
            fetched.onSuccess { cat ->
                if (cat.providers.isNotEmpty()) {
                    baseCatalog = cat
                    val mergedNow = CloudAiHubEngine.mergeCatalogWithCustomRegistry(cat, customPlatforms, customModels)
                    val chosen = mergedNow.providers.firstOrNull { it.id == selectedProviderId }
                        ?: mergedNow.providers.firstOrNull()
                        ?: return@onSuccess
                    selectedProviderId = chosen.id
                    if (chosen.models.none { it.id == selectedModelId } && chosen.models.isNotEmpty()) {
                        selectedModelId = chosen.models.firstOrNull()?.id.orEmpty()
                    }
                }
            }
        }
    }

    val activeProvider = catalog.providers.firstOrNull { it.id == selectedProviderId } ?: catalog.providers.firstOrNull()
    val activeModel = activeProvider?.models?.firstOrNull { it.id == selectedModelId } ?: activeProvider?.models?.firstOrNull()
    val customConfig = activeProvider?.let { ap -> customPlatforms.firstOrNull { it.id == ap.id } }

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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "AI Rewrite Selection (Diff Preview)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                CairnSunkenBox(borderColor = style.ok.copy(alpha = 0.45f)) {
                    Text(
                        text = "Scope Guard: Selected Range Only ($safeStart..$safeEnd)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.ok
                    )
                    Text(
                        text = "Unselected paragraphs, entry title, tags, backups, and all other journal entries stay strictly offline on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                }

                CairnSunkenBox {
                    Text(
                        text = "Outgoing Preview (${redacted.redactedText.length} chars · ${redacted.count} redacted)",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = CairnMonoFamily,
                        color = style.text2
                    )
                    Text(
                        text = redacted.redactedText.ifBlank { "(Empty selection)" },
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = CairnMonoFamily,
                        color = style.text
                    )
                    OutlinedTextField(
                        value = customRedactionRaw,
                        onValueChange = { customRedactionRaw = it },
                        label = { Text("Comma-separated terms to redact") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                CairnSunkenBox {
                    Text(
                        text = "Server Provider & Model (Zero client API keys)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text2
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        catalog.providers.forEach { p ->
                            CairnSelectChip(
                                label = p.label.substringBefore(" (") + if (p.configured) " • Ready" else " • Off",
                                selected = p.id == activeProvider?.id,
                                onClick = {
                                    selectedProviderId = p.id
                                    selectedModelId = p.models.firstOrNull()?.id.orEmpty()
                                },
                                isEmberHighlight = true
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val modelsForProvider = activeProvider?.models.orEmpty()
                        if (modelsForProvider.isEmpty()) {
                            Text(
                                text = "No models registered for this provider yet.",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.warn
                            )
                        } else {
                            modelsForProvider.forEach { m ->
                                CairnSelectChip(
                                    label = m.label,
                                    selected = m.id == activeModel?.id,
                                    onClick = { selectedModelId = m.id },
                                    isEmberHighlight = false
                                )
                            }
                        }
                    }
                    if (activeProvider != null && !activeProvider.configured) {
                        Text(
                            text = activeProvider.statusDetail,
                            style = MaterialTheme.typography.labelSmall,
                            color = style.warn
                        )
                    }
                }

                OutlinedTextField(
                    value = instruction,
                    onValueChange = { instruction = it },
                    label = { Text("Rewrite instruction") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                errorMsg?.let { err ->
                    CairnSunkenBox(borderColor = style.danger) {
                        Text(err, style = MaterialTheme.typography.bodySmall, color = style.danger)
                    }
                }

                preview?.let { rw ->
                    CairnSunkenBox(borderColor = style.lineStrong) {
                        Text(
                            text = "Proposed Diff (${rw.providerLabel})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        rw.diffLines.forEach { ln ->
                            Text(
                                text = (if (ln.kind == "removed") "- " else if (ln.kind == "added") "+ " else "  ") + ln.text,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = CairnMonoFamily,
                                color = if (ln.kind == "removed") style.danger else if (ln.kind == "added") style.emberText else style.text2
                            )
                        }
                        Text(rw.rationale, style = MaterialTheme.typography.labelSmall, color = style.text2)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CairnSecondaryButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(0.8f)
                    ) { Text("Cancel", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    CairnSecondaryButton(
                        onClick = {
                            if (redacted.redactedText.isBlank()) {
                                errorMsg = "Highlight a non-empty journal passage first."
                                return@CairnSecondaryButton
                            }
                            val providerSnapshot = activeProvider
                            val modelSnapshot = activeModel
                            if (providerSnapshot == null || modelSnapshot == null) {
                                errorMsg = "Select a provider with at least one model first."
                                return@CairnSecondaryButton
                            }
                            submitting = true
                            errorMsg = null
                            preview = null
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    CloudAiHubEngine.dispatchRemoteChatCompletion(
                                        baseUrl = gatewayBaseUrl,
                                        providerId = providerSnapshot.id,
                                        modelId = modelSnapshot.id,
                                        mode = "rewrite_selection",
                                        approvedContextText = "",
                                        messages = emptyList(),
                                        selectedExcerpt = redacted.redactedText,
                                        prompt = instruction.trim(),
                                        state = appState,
                                        activeJournalEntryId = target.entryId,
                                        activeJournalBody = target.fullBody,
                                        selectionStart = safeStart,
                                        selectionEnd = safeEnd,
                                        supportsToolCalls = modelSnapshot.supportsToolCalls,
                                        customProviderConfig = customConfig
                                    )
                                }
                                submitting = false
                                if (!res.ok) {
                                    errorMsg = res.errorMessage ?: "Server AI gateway unavailable. Journal text remains untouched."
                                } else {
                                    val prop = res.proposals.firstOrNull { it.toolName == "propose_journal_selection_rewrite" }
                                    val validated = if (prop?.journalRewritePreview != null && prop.validationErrors.isEmpty()) {
                                        prop.journalRewritePreview
                                    } else {
                                        val check = CloudAiHubEngine.validateJournalSelectionRewrite(
                                            entryId = target.entryId,
                                            fullBody = target.fullBody,
                                            selectionStart = safeStart,
                                            selectionEnd = safeEnd,
                                            rewrittenSelection = res.replyText,
                                            rationale = "Selected excerpt polish via server Cloud AI gateway",
                                            providerLabel = "${activeProvider.label} · ${activeModel.label}"
                                        )
                                        if (check.first) check.third else null
                                    }
                                    if (validated == null) {
                                        errorMsg = prop?.validationErrors?.joinToString(" ") ?: "Unable to validate rewrite proposal."
                                    } else {
                                        preview = validated
                                    }
                                }
                            }
                        },
                        enabled = !submitting && redacted.redactedText.isNotBlank(),
                        modifier = Modifier.weight(1.2f)
                    ) { Text(if (submitting) "Generating..." else "Generate Diff", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }

                preview?.let { readyPreview ->
                    CairnPrimaryButton(
                        onClick = { onApproveApply(readyPreview) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Approve & Apply Rewrite") }
                }
            }
        }
    }
}
