package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import com.selfcarehero.nativeapp.ui.components.CairnProgressTrack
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.FieldbookCollection
import com.selfcarehero.nativeapp.domain.FieldbookEngine
import com.selfcarehero.nativeapp.domain.FieldbookGuide
import com.selfcarehero.nativeapp.domain.FieldbookLayoutModes
import com.selfcarehero.nativeapp.domain.FieldbookPreferences
import com.selfcarehero.nativeapp.domain.FieldbookPurposeIds
import com.selfcarehero.nativeapp.domain.FieldbookShapeIds
import com.selfcarehero.nativeapp.domain.FieldbookSortModes
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.addFieldbookSkillEvidenceNote
import com.selfcarehero.nativeapp.ui.assignFieldbookGuideCollection
import com.selfcarehero.nativeapp.ui.closeFieldbook
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.components.FieldbookCollectionCoverCollage
import com.selfcarehero.nativeapp.ui.components.FieldbookPressedMarginRule
import com.selfcarehero.nativeapp.ui.components.FieldbookTypeStamp
import com.selfcarehero.nativeapp.ui.createFeynmanTopicFromFieldbookGuide
import com.selfcarehero.nativeapp.ui.createLearnedCardFromFieldbookGuide
import com.selfcarehero.nativeapp.ui.deleteFieldbookCollection
import com.selfcarehero.nativeapp.ui.deleteFieldbookGuide
import com.selfcarehero.nativeapp.ui.dismissFieldbookSampleGuides
import com.selfcarehero.nativeapp.ui.duplicateFieldbookGuide
import com.selfcarehero.nativeapp.ui.ensureFieldbookInitializedIfNeeded
import com.selfcarehero.nativeapp.ui.exitFieldbookStepMode
import com.selfcarehero.nativeapp.ui.gradeFieldbookRememberCard
import com.selfcarehero.nativeapp.ui.moveFieldbookPurposeOrder
import com.selfcarehero.nativeapp.ui.openReflectForFieldbookGuide
import com.selfcarehero.nativeapp.ui.FieldbookDeleteUndoSnapshot
import com.selfcarehero.nativeapp.ui.captureFieldbookDeleteSnapshot
import com.selfcarehero.nativeapp.ui.recordFieldbookUse
import com.selfcarehero.nativeapp.ui.resetFieldbookChecklistKeys
import com.selfcarehero.nativeapp.ui.restoreDeletedFieldbookGuide
import com.selfcarehero.nativeapp.ui.restoreFieldbookRevision
import com.selfcarehero.nativeapp.ui.saveFieldbookCreationDraft
import com.selfcarehero.nativeapp.ui.scheduleFieldbookTimeBlock
import com.selfcarehero.nativeapp.ui.selectFieldbookGuide
import com.selfcarehero.nativeapp.ui.setFieldbookLayoutMode
import com.selfcarehero.nativeapp.ui.setFieldbookShowLearningDigest
import com.selfcarehero.nativeapp.ui.setFieldbookShowRecentShelf
import com.selfcarehero.nativeapp.ui.setFieldbookSortBy
import com.selfcarehero.nativeapp.ui.startFieldbookStepMode
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.toggleFieldbookArchived
import com.selfcarehero.nativeapp.ui.toggleFieldbookChecklistKey
import com.selfcarehero.nativeapp.ui.toggleFieldbookPinned
import com.selfcarehero.nativeapp.ui.toggleFieldbookProjectCheckpoint
import com.selfcarehero.nativeapp.ui.toggleFieldbookProjectPhaseDone
import com.selfcarehero.nativeapp.ui.toggleFieldbookSkillMilestone
import com.selfcarehero.nativeapp.ui.updateFieldbookDecisionOutcome
import com.selfcarehero.nativeapp.ui.updateFieldbookStepProgress
import com.selfcarehero.nativeapp.ui.upsertFieldbookCollection
import com.selfcarehero.nativeapp.ui.upsertFieldbookGuide
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.max

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FieldbookWorkspaceOverlay(
    viewModel: SanctuaryViewModel,
    onNavigate: (SanctuaryRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val appState by viewModel.appState.collectAsState()
    val journalRecords by viewModel.journalRecords.collectAsState()
    val activeGuideId by viewModel.activeFieldbookGuideId.collectAsState()
    val stepGuideId by viewModel.fieldbookStepSessionGuideId.collectAsState()
    val stepTimeBlockId by viewModel.fieldbookStepSessionTimeBlockId.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.ensureFieldbookInitializedIfNeeded()
    }

    val guides = appState.fieldbookGuides.orEmpty()
    val collections = appState.fieldbookCollections.orEmpty()
    val prefs = appState.fieldbookPreferences ?: FieldbookPreferences()

    var query by rememberSaveable { mutableStateOf("") }
    var purposeFilter by rememberSaveable { mutableStateOf(FieldbookPurposeIds.ALL) }
    var collectionFilter by rememberSaveable { mutableStateOf("all") }
    var shapeFilter by rememberSaveable { mutableStateOf("all") }
    var tagFilter by rememberSaveable { mutableStateOf("all") }
    var contextFilter by rememberSaveable { mutableStateOf("all") }
    var statusFilter by rememberSaveable { mutableStateOf("all") }
    var showArchived by rememberSaveable { mutableStateOf(false) }

    var showGuidedCreate by rememberSaveable { mutableStateOf(false) }
    var showQuickMemory by rememberSaveable { mutableStateOf(false) }
    var showNewCollection by rememberSaveable { mutableStateOf(false) }
    var showPurposeCustomizer by rememberSaveable { mutableStateOf(false) }
    var editingGuideTarget by remember { mutableStateOf<FieldbookGuide?>(null) }
    var useReflectTarget by remember { mutableStateOf<FieldbookGuide?>(null) }
    var scheduleBlockTarget by remember { mutableStateOf<FieldbookGuide?>(null) }
    var collectionPickerTarget by remember { mutableStateOf<FieldbookGuide?>(null) }
    var exportGuideTarget by remember { mutableStateOf<FieldbookGuide?>(null) }
    var deleteConfirmTargetId by remember { mutableStateOf<String?>(null) }
    var lastDeletedSnapshot by remember { mutableStateOf<FieldbookDeleteUndoSnapshot?>(null) }

    LaunchedEffect(lastDeletedSnapshot) {
        if (lastDeletedSnapshot != null) {
            delay(10_000L)
            lastDeletedSnapshot = null
        }
    }

    val stepGuide = stepGuideId?.let { id -> guides.firstOrNull { it.id == id } }
    val activeGuide = activeGuideId?.let { id -> guides.firstOrNull { it.id == id } }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(style.bg)
    ) {
        when {
            stepGuide != null -> {
                FieldbookStepByStepView(
                    guide = stepGuide,
                    allGuides = guides,
                    linkedTimeBlockId = stepTimeBlockId,
                    onUpdateStep = { idx -> viewModel.updateFieldbookStepProgress(stepGuide.id, idx, keepInProgress = true) },
                    onPauseAndExit = { viewModel.exitFieldbookStepMode(pauseForLater = true) },
                    onFinish = {
                        viewModel.exitFieldbookStepMode(pauseForLater = false)
                        useReflectTarget = stepGuide
                    },
                    onOpenSubGuide = { childId -> viewModel.startFieldbookStepMode(childId, stepTimeBlockId) }
                )
            }
            activeGuide != null -> {
                FieldbookUsableGuideView(
                    guide = activeGuide,
                    appState = appState,
                    onBack = { viewModel.selectFieldbookGuide(null) },
                    onStartStepByStep = { viewModel.startFieldbookStepMode(activeGuide.id) },
                    onTogglePin = { viewModel.toggleFieldbookPinned(activeGuide.id) },
                    onEdit = { editingGuideTarget = activeGuide },
                    onUseAndReflect = { useReflectTarget = activeGuide },
                    onScheduleBlock = { scheduleBlockTarget = activeGuide },
                    onOpenCollectionPicker = { collectionPickerTarget = activeGuide },
                    onOpenExport = { exportGuideTarget = activeGuide },
                    onDuplicate = {
                        val copyId = viewModel.duplicateFieldbookGuide(activeGuide.id)
                        if (copyId != null) viewModel.selectFieldbookGuide(copyId)
                    },
                    onToggleArchive = { viewModel.toggleFieldbookArchived(activeGuide.id) },
                    onDeleteRequest = { deleteConfirmTargetId = activeGuide.id },
                    onMarkCheckedToday = {
                        viewModel.upsertFieldbookGuide(
                            activeGuide.copy(lastCheckedDate = DateTimeUtils.todayStr()),
                            "Verified source date"
                        )
                    },
                    onGradeRememberCard = { grade -> viewModel.gradeFieldbookRememberCard(activeGuide.id, grade) },
                    onToggleChecklistKey = { key -> viewModel.toggleFieldbookChecklistKey(activeGuide.id, key) },
                    onResetChecklist = { viewModel.resetFieldbookChecklistKeys(activeGuide.id) },
                    onToggleMilestone = { idx -> viewModel.toggleFieldbookSkillMilestone(activeGuide.id, idx) },
                    onAddSkillEvidence = { note -> viewModel.addFieldbookSkillEvidenceNote(activeGuide.id, note) },
                    onUpdateDecisionOutcome = { branchId, text -> viewModel.updateFieldbookDecisionOutcome(activeGuide.id, branchId, text) },
                    onToggleProjectPhaseDone = { phaseId -> viewModel.toggleFieldbookProjectPhaseDone(activeGuide.id, phaseId) },
                    onToggleProjectCheckpoint = { cpIdx -> viewModel.toggleFieldbookProjectCheckpoint(activeGuide.id, cpIdx) },
                    onOpenLinkedGuide = { childId -> viewModel.selectFieldbookGuide(childId) },
                    onCreateLearnedCard = { viewModel.createLearnedCardFromFieldbookGuide(activeGuide.id) },
                    onCreateFeynmanTopic = { viewModel.createFeynmanTopicFromFieldbookGuide(activeGuide.id) },
                    onOpenThingsLearned = {
                        viewModel.closeFieldbook()
                        viewModel.selectGrowthHub(GrowthHub.THINGS_LEARNED)
                        onNavigate(SanctuaryRoute.GROWTH)
                    },
                    onOpenFeynman = {
                        viewModel.closeFieldbook()
                        viewModel.selectGrowthHub(GrowthHub.RECALL)
                        onNavigate(SanctuaryRoute.GROWTH)
                    },
                    onOpenBecoming = {
                        viewModel.closeFieldbook()
                        viewModel.selectGrowthHub(GrowthHub.STUDIO)
                        onNavigate(SanctuaryRoute.GROWTH)
                    },
                    onOpenReflect = {
                        viewModel.openReflectForFieldbookGuide(activeGuide.id)
                        viewModel.closeFieldbook()
                        onNavigate(SanctuaryRoute.REFLECT)
                    },
                    onOpenTimeBlocking = {
                        viewModel.closeFieldbook()
                        onNavigate(SanctuaryRoute.TIME_BLOCK)
                    }
                )
            }
            else -> {
                FieldbookHomeView(
                    appState = appState,
                    guides = guides,
                    collections = collections,
                    prefs = prefs,
                    query = query,
                    onQueryChange = { query = it },
                    purposeFilter = purposeFilter,
                    onPurposeChange = { purposeFilter = it },
                    collectionFilter = collectionFilter,
                    onCollectionChange = { collectionFilter = it },
                    shapeFilter = shapeFilter,
                    onShapeFilterChange = { shapeFilter = it },
                    tagFilter = tagFilter,
                    onTagFilterChange = { tagFilter = it },
                    contextFilter = contextFilter,
                    onContextFilterChange = { contextFilter = it },
                    statusFilter = statusFilter,
                    onStatusFilterChange = { statusFilter = it },
                    showArchived = showArchived,
                    onToggleShowArchived = { showArchived = !showArchived },
                    onSetLayoutMode = viewModel::setFieldbookLayoutMode,
                    onSetSortBy = viewModel::setFieldbookSortBy,
                    onToggleRecentShelf = { viewModel.setFieldbookShowRecentShelf(!prefs.showRecentShelf) },
                    onToggleLearningDigest = { viewModel.setFieldbookShowLearningDigest(!prefs.showLearningDigest) },
                    onOpenPurposeCustomizer = { showPurposeCustomizer = true },
                    onCloseWorkspace = { viewModel.closeFieldbook() },
                    onOpenGuidedCreate = { showGuidedCreate = true },
                    onDiscardDraft = { viewModel.saveFieldbookCreationDraft(null) },
                    onOpenQuickMemory = { showQuickMemory = true },
                    onOpenNewCollection = { showNewCollection = true },
                    onDeleteCollection = { colId ->
                        if (collectionFilter == colId) collectionFilter = "all"
                        viewModel.deleteFieldbookCollection(colId)
                    },
                    onDismissStarters = { viewModel.dismissFieldbookSampleGuides() },
                    onOpenGuide = { id -> viewModel.selectFieldbookGuide(id) },
                    onStartGuideNow = { id -> viewModel.startFieldbookStepMode(id) }
                )
            }
        }

        lastDeletedSnapshot?.let { snapshot ->
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surfaceRaised,
                border = BorderStroke(1.dp, style.lineStrong),
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Removed '${snapshot.guide.title}'",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    CairnSecondaryButton(
                        onClick = {
                            viewModel.restoreDeletedFieldbookGuide(snapshot)
                            lastDeletedSnapshot = null
                        },
                        isActive = true,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Undo", style = MaterialTheme.typography.labelMedium)
                    }
                    CairnSecondaryButton(
                        onClick = { lastDeletedSnapshot = null },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Dismiss", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }

    if (showGuidedCreate) {
        FieldbookGuidedCreationDialog(
            initialDraft = prefs.creationDraft,
            collections = collections,
            onSaveDraft = viewModel::saveFieldbookCreationDraft,
            onCreateGuide = { created, openFullEditor ->
                val savedId = viewModel.upsertFieldbookGuide(created, "Created guide")
                showGuidedCreate = false
                viewModel.selectFieldbookGuide(savedId)
                if (openFullEditor) {
                    editingGuideTarget = viewModel.appState.value.fieldbookGuides.orEmpty()
                        .firstOrNull { it.id == savedId } ?: created.copy(id = savedId)
                }
            },
            onDismiss = { showGuidedCreate = false }
        )
    }

    if (showQuickMemory) {
        FieldbookQuickMemoryDialog(
            collections = collections,
            onSave = { card ->
                val savedId = viewModel.upsertFieldbookGuide(card, "Quick memory")
                viewModel.selectFieldbookGuide(savedId)
            },
            onDismiss = { showQuickMemory = false }
        )
    }

    if (showNewCollection) {
        FieldbookCollectionDialog(
            onSave = { name, desc -> viewModel.upsertFieldbookCollection(name, desc) },
            onDismiss = { showNewCollection = false }
        )
    }

    if (showPurposeCustomizer) {
        FieldbookPurposeCustomizerDialog(
            purposes = FieldbookEngine.orderedPurposes(prefs),
            onMove = viewModel::moveFieldbookPurposeOrder,
            onDismiss = { showPurposeCustomizer = false }
        )
    }

    collectionPickerTarget?.let { target ->
        FieldbookCollectionPickerDialog(
            guide = target,
            collections = collections,
            onSelectCollection = { colId -> viewModel.assignFieldbookGuideCollection(target.id, colId) },
            onCreateCollection = { name, desc -> viewModel.upsertFieldbookCollection(name, desc) },
            onDismiss = { collectionPickerTarget = null }
        )
    }

    exportGuideTarget?.let { target ->
        FieldbookExportDialog(
            guide = target,
            allGuides = guides,
            useLogs = appState.fieldbookUseLogs.orEmpty(),
            onDismiss = { exportGuideTarget = null }
        )
    }

    editingGuideTarget?.let { target ->
        FieldbookGuideEditorDialog(
            initialGuide = target,
            appState = appState,
            onSave = { updated, note -> viewModel.upsertFieldbookGuide(updated, note) },
            onRestoreRevision = { revId -> viewModel.restoreFieldbookRevision(target.id, revId) },
            onDismiss = { editingGuideTarget = null }
        )
    }

    useReflectTarget?.let { target ->
        FieldbookUseAndReflectDialog(
            guideTitle = target.title,
            onSaveLogOnly = { outcome, worked, changeNext, noticed ->
                viewModel.recordFieldbookUse(
                    guideId = target.id,
                    outcome = outcome,
                    whatWorked = worked,
                    whatToChangeNextTime = changeNext,
                    whatNoticed = noticed
                )
            },
            onSaveAndOpenJournal = { outcome, worked, changeNext, noticed ->
                viewModel.recordFieldbookUse(
                    guideId = target.id,
                    outcome = outcome,
                    whatWorked = worked,
                    whatToChangeNextTime = changeNext,
                    whatNoticed = noticed
                )
                val summaryContext = buildString {
                    append("Outcome: ${outcome.replace('_', ' ')}")
                    if (worked.isNotBlank()) append("\nWhat worked: $worked")
                    if (changeNext.isNotBlank()) append("\nChange next time: $changeNext")
                    if (noticed.isNotBlank()) append("\nNoticed: $noticed")
                }
                viewModel.openReflectForFieldbookGuide(target.id, summaryContext)
                viewModel.closeFieldbook()
                onNavigate(SanctuaryRoute.REFLECT)
            },
            onDismiss = { useReflectTarget = null }
        )
    }

    scheduleBlockTarget?.let { target ->
        FieldbookScheduleBlockDialog(
            guide = target,
            onSchedule = { dateStr, startTime, duration ->
                viewModel.scheduleFieldbookTimeBlock(target.id, dateStr, startTime, duration)
            },
            onDismiss = { scheduleBlockTarget = null }
        )
    }

    deleteConfirmTargetId?.let { id ->
        val impact = remember(appState, id, journalRecords) {
            FieldbookEngine.analyzeDeleteImpact(appState, id, journalRecords)
        }
        FieldbookDeleteConfirmDialog(
            impact = impact,
            onConfirmDelete = {
                lastDeletedSnapshot = viewModel.captureFieldbookDeleteSnapshot(id)
                viewModel.deleteFieldbookGuide(id)
            },
            onDismiss = { deleteConfirmTargetId = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FieldbookHomeView(
    appState: AppState,
    guides: List<FieldbookGuide>,
    collections: List<FieldbookCollection>,
    prefs: FieldbookPreferences,
    query: String,
    onQueryChange: (String) -> Unit,
    purposeFilter: String,
    onPurposeChange: (String) -> Unit,
    collectionFilter: String,
    onCollectionChange: (String) -> Unit,
    shapeFilter: String,
    onShapeFilterChange: (String) -> Unit,
    tagFilter: String,
    onTagFilterChange: (String) -> Unit,
    contextFilter: String,
    onContextFilterChange: (String) -> Unit,
    statusFilter: String,
    onStatusFilterChange: (String) -> Unit,
    showArchived: Boolean,
    onToggleShowArchived: () -> Unit,
    onSetLayoutMode: (String) -> Unit,
    onSetSortBy: (String) -> Unit,
    onToggleRecentShelf: () -> Unit,
    onToggleLearningDigest: () -> Unit,
    onOpenPurposeCustomizer: () -> Unit,
    onCloseWorkspace: () -> Unit,
    onOpenGuidedCreate: () -> Unit,
    onDiscardDraft: () -> Unit,
    onOpenQuickMemory: () -> Unit,
    onOpenNewCollection: () -> Unit,
    onDeleteCollection: (String) -> Unit,
    onDismissStarters: () -> Unit,
    onOpenGuide: (String) -> Unit,
    onStartGuideNow: (String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val today = remember { DateTimeUtils.todayStr() }
    val todayCues = remember(appState.fieldbookGuides, appState.timeBlocks, today) {
        FieldbookEngine.computeTodayFieldbookCues(appState, today)
    }
    val projection = remember(
        guides, collections, prefs, query, purposeFilter, collectionFilter,
        shapeFilter, tagFilter, contextFilter, statusFilter, showArchived, today
    ) {
        FieldbookEngine.buildHomeProjection(
            guides = guides,
            collections = collections,
            preferences = prefs,
            query = query,
            purposeFilter = purposeFilter,
            collectionFilter = collectionFilter,
            includeArchived = showArchived,
            shapeFilter = shapeFilter,
            tagFilter = tagFilter,
            contextFilter = contextFilter,
            statusFilter = statusFilter,
            sortBy = prefs.sortBy,
            todayStr = today
        )
    }
    val collectionMap = remember(collections) { collections.associateBy { it.id } }
    val activePool = remember(guides, showArchived) {
        if (showArchived) guides else guides.filter { !it.archived }
    }
    val hasStarters = remember(guides) { guides.any { it.isSampleStarter } }
    val orderedPurposes = remember(prefs.purposeOrder) { FieldbookEngine.orderedPurposes(prefs) }
    val useLogs = appState.fieldbookUseLogs.orEmpty()

    var overflowOpen by remember { mutableStateOf(false) }
    var filtersExpanded by rememberSaveable { mutableStateOf(false) }
    var digestWindowDays by rememberSaveable { mutableIntStateOf(7) }

    val activeExtraFilterCount = listOf(
        shapeFilter != "all",
        tagFilter != "all",
        contextFilter != "all",
        statusFilter != "all",
        showArchived
    ).count { it }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(style.listSpacing)
    ) {
        // 1. Fieldbook Header + Overflow Menu
        item(key = "home_header") {
            val joyPal = style.categoryPalette("joy")
            CairnCard(borderColor = joyPal.border) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    CairnSectionTitle(
                        title = "Fieldbook",
                        subtitle = "Keep what helps. Find it when it matters · ${collections.size} collections",
                        categoryKey = "joy",
                        icon = CairnIcons.BookOpen,
                        badgeText = "${projection.totalActiveCount} guides",
                        modifier = Modifier.weight(1f)
                    )

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box {
                            IconButton(
                                onClick = { overflowOpen = true },
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(
                                    imageVector = CairnIcons.MoreHorizontal,
                                    contentDescription = "Fieldbook layout and display options",
                                    tint = style.text
                                )
                            }
                            DropdownMenu(
                                expanded = overflowOpen,
                                onDismissRequest = { overflowOpen = false },
                                containerColor = style.surfaceRaised
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Layout: List" + if (prefs.layoutMode == FieldbookLayoutModes.LIST) " (active)" else "") },
                                    onClick = { onSetLayoutMode(FieldbookLayoutModes.LIST); overflowOpen = false }
                                )
                                DropdownMenuItem(
                                    text = { Text("Layout: Compact Grid" + if (prefs.layoutMode == FieldbookLayoutModes.COMPACT_GRID) " (active)" else "") },
                                    onClick = { onSetLayoutMode(FieldbookLayoutModes.COMPACT_GRID); overflowOpen = false }
                                )
                                DropdownMenuItem(
                                    text = { Text("Layout: Visual Shelf" + if (prefs.layoutMode == FieldbookLayoutModes.VISUAL_SHELF) " (active)" else "") },
                                    onClick = { onSetLayoutMode(FieldbookLayoutModes.VISUAL_SHELF); overflowOpen = false }
                                )
                                HorizontalDivider(color = style.line)
                                DropdownMenuItem(
                                    text = { Text("Customize purpose shortcuts") },
                                    onClick = { overflowOpen = false; onOpenPurposeCustomizer() }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (prefs.showRecentShelf) "Hide Recently Used" else "Show Recently Used") },
                                    onClick = { onToggleRecentShelf(); overflowOpen = false }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (prefs.showLearningDigest) "Hide What You've Been Learning" else "Show What You've Been Learning") },
                                    onClick = { onToggleLearningDigest(); overflowOpen = false }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (showArchived) "Hide Archived Guides" else "Show Archived Guides") },
                                    onClick = { onToggleShowArchived(); overflowOpen = false }
                                )
                                if (hasStarters) {
                                    DropdownMenuItem(
                                        text = { Text("Clear Sample Guides") },
                                        onClick = { onDismissStarters(); overflowOpen = false }
                                    )
                                }
                            }
                        }
                        CairnSecondaryButton(
                            onClick = onCloseWorkspace,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Back", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                // 2. Universal Search + Collapsible Filter & Sort Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        label = { Text("Search titles, steps, situations, sources…") },
                        leadingIcon = { Icon(CairnIcons.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    CairnSecondaryButton(
                        onClick = { filtersExpanded = !filtersExpanded },
                        isActive = filtersExpanded || activeExtraFilterCount > 0,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(CairnIcons.SlidersHorizontal, contentDescription = "Filter and sort", modifier = Modifier.size(16.dp))
                        if (activeExtraFilterCount > 0) {
                            Spacer(Modifier.width(4.dp))
                            Text("$activeExtraFilterCount", style = MaterialTheme.typography.labelSmall, fontFamily = CairnMonoFamily)
                        }
                    }
                }

                if (filtersExpanded) {
                    val joyPal = style.categoryPalette("joy")
                    CairnSunkenBox(borderColor = joyPal.border) {
                        Text("Sort By", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                FieldbookSortModes.EDITED to "Edited",
                                FieldbookSortModes.USED to "Used",
                                FieldbookSortModes.CREATED to "Created",
                                FieldbookSortModes.TITLE to "Title A–Z"
                            ).forEach { (id, lbl) ->
                                CairnSelectChip(label = lbl, selected = prefs.sortBy == id, onClick = { onSetSortBy(id) }, categoryKey = "joy")
                            }
                        }

                        Text("Status & Freshness", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "all" to "All",
                                "pinned" to "Pinned",
                                "in_progress" to "In Progress",
                                "recent" to "Recently Used",
                                "due" to "Due Refresh"
                            ).forEach { (id, lbl) ->
                                CairnSelectChip(label = lbl, selected = statusFilter == id, onClick = { onStatusFilterChange(id) }, categoryKey = "health")
                            }
                        }

                        Text("Guide Shape", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            CairnSelectChip(label = "All shapes", selected = shapeFilter == "all", onClick = { onShapeFilterChange("all") }, categoryKey = "learning")
                            FieldbookEngine.SHAPE_CATALOG.forEach { sm ->
                                CairnSelectChip(label = sm.label, selected = shapeFilter == sm.id, onClick = { onShapeFilterChange(sm.id) }, categoryKey = "learning")
                            }
                        }

                        if (projection.availableTags.isNotEmpty()) {
                            Text("Tags", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                CairnSelectChip(label = "All tags", selected = tagFilter == "all", onClick = { onTagFilterChange("all") }, categoryKey = "systems")
                                projection.availableTags.take(12).forEach { tag ->
                                    CairnSelectChip(label = "#$tag", selected = tagFilter == tag, onClick = { onTagFilterChange(tag) }, categoryKey = "systems")
                                }
                            }
                        }

                        if (projection.availableContexts.isNotEmpty()) {
                            Text("Context", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                CairnSelectChip(label = "Any context", selected = contextFilter == "all", onClick = { onContextFilterChange("all") }, categoryKey = "deep-work")
                                projection.availableContexts.take(8).forEach { ctx ->
                                    CairnSelectChip(label = ctx, selected = contextFilter == ctx, onClick = { onContextFilterChange(ctx) }, categoryKey = "deep-work")
                                }
                            }
                        }

                        if (activeExtraFilterCount > 0 || purposeFilter != FieldbookPurposeIds.ALL || collectionFilter != "all" || query.isNotBlank()) {
                            CairnSecondaryButton(
                                onClick = {
                                    onQueryChange("")
                                    onPurposeChange(FieldbookPurposeIds.ALL)
                                    onCollectionChange("all")
                                    onShapeFilterChange("all")
                                    onTagFilterChange("all")
                                    onContextFilterChange("all")
                                    onStatusFilterChange("all")
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) { Text("Clear all filters") }
                        }
                    }
                }

                // Resume draft strip if user left creation midway
                prefs.creationDraft?.let { draft ->
                    val joyPal = style.categoryPalette("joy")
                    CairnCard(color = joyPal.soft.copy(alpha = 0.55f), borderColor = joyPal.border) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CairnSectionTitle(
                                title = draft.title.ifBlank { FieldbookEngine.shapeMeta(draft.shape).label },
                                subtitle = "Unfinished draft",
                                categoryKey = "joy",
                                icon = CairnIcons.Edit3,
                                modifier = Modifier.weight(1f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                CairnSecondaryButton(onClick = onDiscardDraft, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)) {
                                    Text("Discard", style = MaterialTheme.typography.labelSmall)
                                }
                                CairnPrimaryButton(onClick = onOpenGuidedCreate, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                                    Text("Resume", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                // 3. Capture Buttons (+ Make a guide & Quick Memory)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnPrimaryButton(
                        onClick = onOpenGuidedCreate,
                        modifier = Modifier.weight(1.25f).heightIn(min = 48.dp)
                    ) {
                        Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Make a guide")
                    }
                    CairnSecondaryButton(
                        onClick = onOpenQuickMemory,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text("Quick memory")
                    }
                }
            }
        }

        // 4. Pick Up Again Shelf
        if (projection.pickupGuides.isNotEmpty() && query.isBlank()) {
            item(key = "home_pickup") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CairnSectionTitle(
                        title = "Pick Up Again",
                        categoryKey = "learning",
                        icon = CairnIcons.BookOpen
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(projection.pickupGuides, key = { "pickup_${it.id}" }) { guide ->
                            val nextLabel = FieldbookEngine.pickupNextUseLabel(guide, todayCues)
                            Surface(
                                shape = RoundedCornerShape(style.cardCorner),
                                color = style.surface,
                                border = BorderStroke(1.dp, if (guide.inProgressStepMode || guide.pinned) style.ember.copy(alpha = 0.6f) else style.line),
                                tonalElevation = 0.dp,
                                modifier = Modifier
                                    .width(248.dp)
                                    .heightIn(min = 122.dp)
                                    .clip(RoundedCornerShape(style.cardCorner))
                                    .clickable(role = Role.Button) { onOpenGuide(guide.id) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        FieldbookTypeStamp(shapeId = guide.shape, accentEmber = guide.pinned || guide.inProgressStepMode, size = 36.dp)
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = guide.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = style.text,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = nextLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = CairnMonoFamily,
                                                color = if (guide.inProgressStepMode) style.emberText else style.text2,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (guide.useCount > 0) "Used ${guide.useCount}×" else FieldbookEngine.shapeMeta(guide.shape).label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = CairnMonoFamily,
                                            color = style.text3
                                        )
                                        CairnSecondaryButton(
                                            onClick = { onStartGuideNow(guide.id) },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text(if (guide.inProgressStepMode) "Resume" else "Use", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Browse by Purpose (Customisable order)
        item(key = "home_purpose") {
            CairnCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CairnSectionTitle(
                        title = "What Do You Need?",
                        categoryKey = "systems",
                        icon = CairnIcons.Compass,
                        modifier = Modifier.weight(1f)
                    )
                    CairnSecondaryButton(
                        onClick = onOpenPurposeCustomizer,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Reorder", style = MaterialTheme.typography.labelSmall) }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val allCount = activePool.size
                    val options = listOf(FieldbookPurposeIds.ALL to "All ($allCount)") +
                        orderedPurposes.map { pm ->
                            val cnt = activePool.count { it.purpose == pm.id }
                            pm.id to if (cnt > 0) "${pm.label} ($cnt)" else pm.label
                        }
                    options.forEach { (id, lbl) ->
                        val active = purposeFilter == id
                        CairnSelectChip(
                            label = lbl,
                            selected = active,
                            onClick = { onPurposeChange(id) },
                            isEmberHighlight = true,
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

        // 6. Curated Collections Shelf (distinct shelf cards with description + own cover collage)
        item(key = "home_collections") {
            CairnCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CairnSectionTitle(
                        title = "Your Collections",
                        categoryKey = "joy",
                        icon = CairnIcons.FolderOpen,
                        modifier = Modifier.weight(1f)
                    )
                    CairnSecondaryButton(
                        onClick = onOpenNewCollection,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("+ Collection", style = MaterialTheme.typography.labelSmall) }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    item(key = "col_all") {
                        FieldbookCollectionShelfTile(
                            name = "All folders",
                            description = "Browse every active guide together",
                            guidesInCollection = activePool,
                            countOverride = activePool.size,
                            selected = collectionFilter == "all",
                            onClick = { onCollectionChange("all") }
                        )
                    }
                    item(key = "col_unsorted") {
                        val unsortedGuides = activePool.filter { it.collectionId.isNullOrBlank() || collectionMap[it.collectionId] == null }
                        FieldbookCollectionShelfTile(
                            name = "No folder yet",
                            description = "Quick captures & guides before sorting",
                            guidesInCollection = unsortedGuides,
                            countOverride = projection.unsortedCount,
                            selected = collectionFilter == "unsorted",
                            onClick = { onCollectionChange("unsorted") }
                        )
                    }
                    items(collections, key = { "col_shelf_${it.id}" }) { col ->
                        val colGuides = activePool.filter { it.collectionId == col.id }
                        FieldbookCollectionShelfTile(
                            name = col.name,
                            description = col.description.ifBlank { "Curated folder" },
                            guidesInCollection = colGuides,
                            countOverride = colGuides.size,
                            selected = collectionFilter == col.id,
                            onClick = { onCollectionChange(col.id) }
                        )
                    }
                }

                if (collectionFilter != "all" && collectionFilter != "unsorted") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = collectionMap[collectionFilter]?.let { "${it.name}: ${it.description}" } ?: "Filtered folder",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2,
                            modifier = Modifier.weight(1f)
                        )
                        CairnSecondaryButton(
                            onClick = { onDeleteCollection(collectionFilter) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Remove folder", color = style.danger, style = MaterialTheme.typography.labelSmall) }
                    }
                }
            }
        }

        // 7. Layered Guides Results (List | Compact Grid | Visual Shelf)
        item(key = "home_results_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CairnSectionTitle(
                    title = if (query.isNotBlank()) "Matches" else "Your Guides",
                    categoryKey = "learning",
                    icon = CairnIcons.Layers,
                    badgeText = "${projection.filteredGuides.size}",
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${prefs.layoutMode.replace('_', ' ')} · sorted by ${prefs.sortBy}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = CairnMonoFamily,
                    color = style.text3
                )
            }
        }

        if (projection.filteredGuides.isEmpty()) {
            item(key = "home_empty") {
                CairnCard {
                    Text(
                        text = if (query.isNotBlank()) "No guides match '$query'" else "No guides match these filters yet",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        text = "Try clearing a filter, or capture a new recipe, checklist, conversation script, or quick memory card.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    CairnPrimaryButton(
                        onClick = onOpenGuidedCreate,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Make a guide") }
                }
            }
        } else {
            when (prefs.layoutMode) {
                FieldbookLayoutModes.COMPACT_GRID -> {
                    items(projection.filteredGuides.chunked(2), key = { row -> row.joinToString("_") { it.id } }) { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            pair.forEach { guide ->
                                FieldbookCompactGridCard(
                                    guide = guide,
                                    onClick = { onOpenGuide(guide.id) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
                FieldbookLayoutModes.VISUAL_SHELF -> {
                    items(projection.filteredGuides, key = { "shelf_${it.id}" }) { guide ->
                        FieldbookVisualShelfCard(
                            guide = guide,
                            collectionName = guide.collectionId?.let { collectionMap[it]?.name } ?: "No folder yet",
                            onOpen = { onOpenGuide(guide.id) },
                            onUseNow = { onStartGuideNow(guide.id) }
                        )
                    }
                }
                else -> {
                    items(projection.filteredGuides, key = { "list_${it.id}" }) { guide ->
                        val colName = guide.collectionId?.let { collectionMap[it]?.name } ?: "No folder yet"
                        when {
                            guide.pinned -> FieldbookPinnedCoverCard(
                                guide = guide,
                                collectionName = colName,
                                onOpen = { onOpenGuide(guide.id) },
                                onUseNow = { onStartGuideNow(guide.id) }
                            )
                            guide.shape == FieldbookShapeIds.REMEMBER_CARD && guide.steps.isEmpty() -> FieldbookCompactSlipCard(
                                guide = guide,
                                collectionName = colName,
                                onOpen = { onOpenGuide(guide.id) }
                            )
                            else -> FieldbookListRowCard(
                                guide = guide,
                                collectionName = colName,
                                onOpen = { onOpenGuide(guide.id) },
                                onUseNow = { onStartGuideNow(guide.id) }
                            )
                        }
                    }
                }
            }
        }

        // 8. Optional Weekly / Monthly "What you've been learning" Digest
        if (prefs.showLearningDigest) {
            item(key = "home_learning_digest") {
                val digest = remember(appState, digestWindowDays, today) {
                    FieldbookEngine.buildLearningDigest(appState, digestWindowDays, today)
                }
                CairnCard(borderColor = style.lineStrong) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            CairnSectionTitle(
                                title = "What You've Been Learning",
                                subtitle = digest.windowLabel,
                                categoryKey = "learning",
                                icon = CairnIcons.Sparkles
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            CairnSelectChip(label = "Week", selected = digestWindowDays == 7, onClick = { digestWindowDays = 7 }, isEmberHighlight = true)
                            CairnSelectChip(label = "Month", selected = digestWindowDays == 30, onClick = { digestWindowDays = 30 }, isEmberHighlight = true)
                        }
                    }
                    Text(digest.headline, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = style.text)
                    if (digest.pathwaysPractisedNames.isNotEmpty() || digest.skillsPractisedNames.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            digest.pathwaysPractisedNames.forEach { CairnTagBadge(text = "Direction: $it", isEmber = true) }
                            digest.skillsPractisedNames.forEach { CairnTagBadge(text = "Skill: $it") }
                        }
                    }
                    digest.highlightedTakeaways.forEach { line ->
                        CairnSunkenBox {
                            Text(line, style = MaterialTheme.typography.bodySmall, color = style.text)
                        }
                    }
                }
            }
        }

        // 9. Hideable Secondary Recently Used Activity Trail (shows where in Cairn it helped)
        if (projection.recentGuides.isNotEmpty()) {
            item(key = "home_recent_trail") {
                CairnCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CairnSectionTitle(
                            title = "Recently Used",
                            categoryKey = "rest",
                            icon = CairnIcons.Clock,
                            modifier = Modifier.weight(1f)
                        )
                        CairnSecondaryButton(
                            onClick = onToggleRecentShelf,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text(if (prefs.showRecentShelf) "Hide" else "Show", style = MaterialTheme.typography.labelSmall) }
                    }
                    if (prefs.showRecentShelf) {
                        projection.recentGuides.forEach { g ->
                            val subtitle = FieldbookEngine.recentActivitySubtitle(g, useLogs)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(style.smallCorner))
                                    .clickable(role = Role.Button) { onOpenGuide(g.id) }
                                    .padding(vertical = 8.dp, horizontal = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(g.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = style.text)
                                    Text(subtitle, style = MaterialTheme.typography.labelSmall, fontFamily = CairnMonoFamily, color = style.text2)
                                }
                                Icon(CairnIcons.ChevronRight, contentDescription = null, tint = style.text3, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        item(key = "home_footer_controls") {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnSecondaryButton(
                    onClick = onToggleLearningDigest,
                    isActive = prefs.showLearningDigest,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(if (prefs.showLearningDigest) "Hide Learning Summary" else "What You've Been Learning")
                }
                CairnSecondaryButton(
                    onClick = onToggleShowArchived,
                    isActive = showArchived,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(if (showArchived) "Hide Archived" else "Show Archived")
                }
                if (hasStarters) {
                    CairnSecondaryButton(
                        onClick = onDismissStarters,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Clear Sample Guides")
                    }
                }
            }
        }
    }
}

@Composable
private fun FieldbookCollectionShelfTile(
    name: String,
    description: String,
    guidesInCollection: List<FieldbookGuide>,
    countOverride: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    Surface(
        shape = RoundedCornerShape(style.cardCorner),
        color = if (selected) style.emberSoft else style.surfaceSunken,
        border = BorderStroke(1.dp, if (selected) style.ember else style.lineStrong),
        tonalElevation = 0.dp,
        modifier = Modifier
            .width(210.dp)
            .heightIn(min = 118.dp)
            .clip(RoundedCornerShape(style.cardCorner))
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics {
                role = Role.Tab
                this.selected = selected
            }
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FieldbookCollectionCoverCollage(guides = guidesInCollection)
                Text(
                    text = "$countOverride",
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = CairnMonoFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) style.emberText else style.text2
                )
            }
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) style.emberText else style.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = description,
                style = MaterialTheme.typography.labelSmall,
                color = style.text2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FieldbookPinnedCoverCard(
    guide: FieldbookGuide,
    collectionName: String,
    onOpen: () -> Unit,
    onUseNow: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val ready = remember(guide) { FieldbookEngine.isGuideUsableReady(guide) }
    val shapeLabel = FieldbookEngine.shapeMeta(guide.shape).label
    CairnCard(
        borderColor = style.ember.copy(alpha = 0.65f),
        color = style.surfaceRaised,
        modifier = Modifier
            .clip(RoundedCornerShape(style.cardCorner))
            .clickable(role = Role.Button, onClick = onOpen)
    ) {
        FieldbookPressedMarginRule(accentEmber = true)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FieldbookTypeStamp(shapeId = guide.shape, accentEmber = true, size = 46.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Pinned · $shapeLabel",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.emberText
                    )
                    Text(
                        text = guide.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                }
            }
            if (ready) {
                CairnTagBadge(text = "Ready to use", isEmber = true)
            }
        }
        val preview = guide.whenToUse.ifBlank { guide.summary }
        if (preview.isNotBlank()) {
            Text(
                text = preview,
                style = MaterialTheme.typography.bodySmall,
                color = style.text2,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = buildString {
                    append(collectionName)
                    if (guide.useCount > 0) append(" · Used ${guide.useCount}×")
                },
                style = MaterialTheme.typography.labelSmall,
                fontFamily = CairnMonoFamily,
                color = style.text3
            )
            CairnPrimaryButton(
                onClick = onUseNow,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Use this", style = MaterialTheme.typography.labelSmall) }
        }
    }
}

@Composable
private fun FieldbookCompactSlipCard(
    guide: FieldbookGuide,
    collectionName: String,
    onOpen: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    Surface(
        shape = RoundedCornerShape(style.smallCorner),
        color = style.surfaceSunken,
        border = BorderStroke(1.dp, style.lineStrong),
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(style.smallCorner))
            .clickable(role = Role.Button, onClick = onOpen)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FieldbookTypeStamp(shapeId = guide.shape, accentEmber = false, size = 34.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = guide.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val slipNote = guide.rememberCard?.whatToRemember?.ifBlank { guide.summary } ?: guide.summary
                if (slipNote.isNotBlank()) {
                    Text(
                        text = slipNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                text = collectionName,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = CairnMonoFamily,
                color = style.text3
            )
        }
    }
}

@Composable
private fun FieldbookListRowCard(
    guide: FieldbookGuide,
    collectionName: String,
    onOpen: () -> Unit,
    onUseNow: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val shapeLabel = FieldbookEngine.shapeMeta(guide.shape).label
    val ready = remember(guide) { FieldbookEngine.isGuideUsableReady(guide) }
    CairnCard(
        borderColor = style.line,
        modifier = Modifier
            .clip(RoundedCornerShape(style.cardCorner))
            .clickable(role = Role.Button, onClick = onOpen)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            FieldbookTypeStamp(shapeId = guide.shape, accentEmber = guide.pinned, size = 40.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = guide.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                if (guide.whenToUse.isNotBlank() || guide.summary.isNotBlank()) {
                    Text(
                        text = guide.whenToUse.ifBlank { guide.summary },
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = buildString {
                        append(shapeLabel)
                        append(" · ").append(collectionName)
                        if (ready) append(" · Ready to use")
                        if (guide.safetyCritical) append(" · Source verified")
                        if (guide.useCount > 0) append(" · Used ${guide.useCount}×")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = CairnMonoFamily,
                    color = style.text3
                )
            }
            CairnSecondaryButton(
                onClick = onUseNow,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Use", style = MaterialTheme.typography.labelSmall) }
        }
    }
}

@Composable
private fun FieldbookCompactGridCard(
    guide: FieldbookGuide,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val ready = remember(guide) { FieldbookEngine.isGuideUsableReady(guide) }
    Surface(
        shape = RoundedCornerShape(style.cardCorner),
        color = style.surface,
        border = BorderStroke(1.dp, if (guide.pinned) style.ember.copy(alpha = 0.5f) else style.line),
        tonalElevation = 0.dp,
        modifier = modifier
            .heightIn(min = 132.dp)
            .clip(RoundedCornerShape(style.cardCorner))
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FieldbookTypeStamp(shapeId = guide.shape, accentEmber = guide.pinned, size = 32.dp)
                when {
                    guide.useCount > 0 -> CairnTagBadge(text = "${guide.useCount}×", isEmber = true)
                    ready -> CairnTagBadge(text = "Ready")
                }
            }
            Text(
                text = guide.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = style.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = FieldbookEngine.shapeMeta(guide.shape).label,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = CairnMonoFamily,
                color = style.text2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FieldbookVisualShelfCard(
    guide: FieldbookGuide,
    collectionName: String,
    onOpen: () -> Unit,
    onUseNow: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    Surface(
        shape = RoundedCornerShape(style.cardCorner),
        color = style.surface,
        border = BorderStroke(1.dp, style.lineStrong),
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(style.cardCorner))
            .clickable(role = Role.Button, onClick = onOpen)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(if (guide.pinned || guide.safetyCritical) style.ember else style.primary)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        FieldbookTypeStamp(shapeId = guide.shape, accentEmber = guide.pinned, size = 32.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(guide.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                            Text("${FieldbookEngine.purposeMeta(guide.purpose).label} · $collectionName", style = MaterialTheme.typography.labelSmall, fontFamily = CairnMonoFamily, color = style.text2)
                        }
                    }
                    CairnPrimaryButton(
                        onClick = onUseNow,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Use this", style = MaterialTheme.typography.labelSmall) }
                }
                if (guide.summary.isNotBlank()) {
                    Text(guide.summary, style = MaterialTheme.typography.bodySmall, color = style.text2, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FieldbookUsableGuideView(
    guide: FieldbookGuide,
    appState: AppState,
    onBack: () -> Unit,
    onStartStepByStep: () -> Unit,
    onTogglePin: () -> Unit,
    onEdit: () -> Unit,
    onUseAndReflect: () -> Unit,
    onScheduleBlock: () -> Unit,
    onOpenCollectionPicker: () -> Unit,
    onOpenExport: () -> Unit,
    onDuplicate: () -> Unit,
    onToggleArchive: () -> Unit,
    onDeleteRequest: () -> Unit,
    onMarkCheckedToday: () -> Unit,
    onGradeRememberCard: (String) -> Unit,
    onToggleChecklistKey: (String) -> Unit,
    onResetChecklist: () -> Unit,
    onToggleMilestone: (Int) -> Unit,
    onAddSkillEvidence: (String) -> Unit,
    onUpdateDecisionOutcome: (String?, String) -> Unit,
    onToggleProjectPhaseDone: (String) -> Unit,
    onToggleProjectCheckpoint: (Int) -> Unit,
    onOpenLinkedGuide: (String) -> Unit,
    onCreateLearnedCard: () -> Unit,
    onCreateFeynmanTopic: () -> Unit,
    onOpenThingsLearned: () -> Unit,
    onOpenFeynman: () -> Unit,
    onOpenBecoming: () -> Unit,
    onOpenReflect: () -> Unit,
    onOpenTimeBlocking: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val allGuides = appState.fieldbookGuides.orEmpty()
    val linkedGuides = remember(allGuides, guide) { FieldbookEngine.resolveLinkedGuides(allGuides, guide) }
    val evidence = remember(appState, guide.id) { FieldbookEngine.summarizeEvidenceForGuide(appState, guide.id) }
    val isReady = remember(guide) { FieldbookEngine.isGuideUsableReady(guide) }
    val guideUseLogs = remember(appState.fieldbookUseLogs, guide.id) {
        appState.fieldbookUseLogs.orEmpty().filter { it.guideId == guide.id }.sortedByDescending { it.timestampMs }
    }
    val linkedBlocks = remember(appState.timeBlocks, guide.id) {
        appState.timeBlocks.orEmpty().filter { it.linkedEntityType == "fieldbook" && it.linkedEntityId == guide.id }
    }
    val linkedSkills = remember(appState.nodes, guide.linkedSkillIds) {
        appState.nodes.filter { it.id in guide.linkedSkillIds }
    }
    val linkedPathways = remember(appState.becomingPathways, guide.linkedBecomingPathwayIds) {
        appState.becomingPathways.orEmpty().filter { it.id in guide.linkedBecomingPathwayIds }
    }
    val colName = remember(appState.fieldbookCollections, guide.collectionId) {
        appState.fieldbookCollections.orEmpty().firstOrNull { it.id == guide.collectionId }?.name ?: "No folder yet"
    }

    var showContentsIndex by rememberSaveable(guide.id) { mutableStateOf(false) }
    var showPrivatePrep by rememberSaveable(guide.id) { mutableStateOf(false) }
    var showRehearsal by rememberSaveable(guide.id) { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var revealRememberAnswer by rememberSaveable(guide.id) { mutableStateOf(false) }
    var recipeMultiplier by rememberSaveable(guide.id) { mutableStateOf(1.0) }
    var checkedIngredients by rememberSaveable(guide.id) { mutableStateOf(emptySet<String>()) }
    var checkedSafeChecks by rememberSaveable(guide.id) { mutableStateOf(emptySet<Int>()) }
    var selectedSymptomIdx by rememberSaveable(guide.id) { mutableIntStateOf(-1) }
    var selectedDecisionBranch by rememberSaveable(guide.id) { mutableStateOf<String?>(null) }
    var decisionOutcomeInput by rememberSaveable(guide.id) { mutableStateOf(guide.decision?.chosenOutcome ?: "") }
    var skillEvidenceInput by rememberSaveable(guide.id) { mutableStateOf("") }
    val stepSeq = remember(allGuides, guide) { FieldbookEngine.buildStepSequence(allGuides, guide) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(style.listSpacing)
    ) {
        // 1. Persistent Header & Top Actions (Back, Pin, Edit, Overflow)
        item(key = "guide_header_${guide.id}") {
            CairnCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CairnSecondaryButton(
                        onClick = onBack,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(CairnIcons.ChevronLeft, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Library")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        CairnSecondaryButton(
                            onClick = onTogglePin,
                            isActive = guide.pinned,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(if (guide.pinned) "Pinned" else "Pin", style = MaterialTheme.typography.labelSmall)
                        }
                        CairnSecondaryButton(
                            onClick = onEdit,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Edit", style = MaterialTheme.typography.labelSmall)
                        }
                        Box {
                            IconButton(
                                onClick = { showMoreMenu = true },
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(CairnIcons.MoreHorizontal, contentDescription = "More actions for ${guide.title}", tint = style.text)
                            }
                            DropdownMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false },
                                containerColor = style.surfaceRaised
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Add to collection ($colName)") },
                                    onClick = { showMoreMenu = false; onOpenCollectionPicker() }
                                )
                                DropdownMenuItem(
                                    text = { Text("Schedule practice block") },
                                    onClick = { showMoreMenu = false; onScheduleBlock() }
                                )
                                DropdownMenuItem(
                                    text = { Text("Duplicate guide") },
                                    onClick = { showMoreMenu = false; onDuplicate() }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (guide.archived) "Restore from archive" else "Archive guide") },
                                    onClick = { showMoreMenu = false; onToggleArchive() }
                                )
                                DropdownMenuItem(
                                    text = { Text("Export / share text") },
                                    onClick = { showMoreMenu = false; onOpenExport() }
                                )
                                HorizontalDivider(color = style.line)
                                DropdownMenuItem(
                                    text = { Text("Delete guide", color = style.danger) },
                                    onClick = { showMoreMenu = false; onDeleteRequest() }
                                )
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    FieldbookTypeStamp(shapeId = guide.shape, accentEmber = true, size = 48.dp)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "${FieldbookEngine.shapeMeta(guide.shape).label} · ${FieldbookEngine.purposeMeta(guide.purpose).label}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.emberText
                        )
                        Text(
                            text = guide.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text,
                            modifier = Modifier.semantics { heading() }
                        )
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (isReady) CairnTagBadge(text = "Ready to use", isEmber = true)
                    CairnTagBadge(text = colName)
                    guide.contextTags.forEach { CairnTagBadge(text = it) }
                    guide.tags.forEach { CairnTagBadge(text = "#$it") }
                }

                if (guide.whenToUse.isNotBlank()) {
                    CairnSunkenBox(borderColor = style.lineStrong) {
                        Text("When to use this", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                        Text(guide.whenToUse, style = MaterialTheme.typography.bodySmall, color = style.text)
                    }
                }
                if (guide.summary.isNotBlank()) {
                    Text(guide.summary, style = MaterialTheme.typography.bodyMedium, color = style.text)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnPrimaryButton(
                        onClick = onStartStepByStep,
                        modifier = Modifier.weight(1.25f).heightIn(min = 48.dp)
                    ) {
                        Text(if (guide.inProgressStepMode) "Resume step ${guide.lastStepIndex + 1}" else "Use this")
                    }
                    CairnSecondaryButton(
                        onClick = onUseAndReflect,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text("Record use")
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CairnSecondaryButton(
                        onClick = onScheduleBlock,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Schedule practice", style = MaterialTheme.typography.labelSmall) }
                    CairnSecondaryButton(
                        onClick = onOpenCollectionPicker,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Add to collection", style = MaterialTheme.typography.labelSmall) }
                }
            }
        }

        // 2. Safety & Source Strip (prominent for safety-critical or reference guides, zero gamification)
        if (guide.safetyCritical || guide.shape == FieldbookShapeIds.REFERENCE_GUIDE || guide.sourceAttribution.isNotBlank() || !guide.lastCheckedDate.isNullOrBlank()) {
            item(key = "guide_source_${guide.id}") {
                CairnCard(borderColor = if (guide.safetyCritical) style.warn else style.lineStrong) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            CairnSectionTitle(
                                title = if (guide.safetyCritical) "Safety & Source Verification" else "Source & Accuracy",
                                categoryKey = if (guide.safetyCritical) "deep-work" else "systems",
                                icon = CairnIcons.Shield
                            )
                            Text(
                                text = guide.sourceAttribution.ifBlank { "Personal field note — verify critical details against your primary source" },
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text
                            )
                            Text(
                                text = "Last checked: ${guide.lastCheckedDate ?: "Not dated yet"}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = CairnMonoFamily,
                                color = style.text2
                            )
                        }
                        CairnSecondaryButton(
                            onClick = onMarkCheckedToday,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Checked today", style = MaterialTheme.typography.labelSmall) }
                    }
                }
            }
        }

        // 3. Collapsible Contents Index for longer or multi-part guides
        if (stepSeq.size >= 4 || linkedGuides.isNotEmpty()) {
            item(key = "guide_contents_${guide.id}") {
                CairnCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(style.smallCorner))
                            .clickable(role = Role.Button) { showContentsIndex = !showContentsIndex }
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CairnSectionTitle(
                            title = "Contents Index",
                            categoryKey = "learning",
                            icon = CairnIcons.BookOpen,
                            badgeText = "${stepSeq.size} steps",
                            modifier = Modifier.weight(1f)
                        )
                        Text(if (showContentsIndex) "Hide" else "Show", style = MaterialTheme.typography.labelSmall, color = style.emberText)
                    }
                    if (showContentsIndex) {
                        stepSeq.forEach { st ->
                            Text(
                                text = "${st.stepIndex + 1}. ${st.step.title}" + if (st.isFromSubGuide) " (from ${st.ownerGuideTitle})" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2
                            )
                        }
                    }
                }
            }
        }

        // 4a. Quick Memory Card (Prompt & Reveal + Again/Hard/Good/Easy)
        if (guide.shape == FieldbookShapeIds.REMEMBER_CARD) {
            item(key = "guide_remember_${guide.id}") {
                val rc = guide.rememberCard
                val promptLine = rc?.recallCue?.ifBlank { guide.whenToUse } ?: guide.whenToUse.ifBlank { guide.title }
                val answerLine = rc?.whatToRemember?.ifBlank { guide.summary } ?: guide.summary.ifBlank { guide.referenceNotes }
                CairnCard(borderColor = style.categoryPalette("learning").border) {
                    CairnSectionTitle(
                        title = "Recall & Keep Fresh",
                        categoryKey = "learning",
                        icon = CairnIcons.Brain
                    )
                    CairnSunkenBox {
                        Text("Prompt / Cue", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                        Text(promptLine, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = style.text)
                    }
                    if (!revealRememberAnswer) {
                        CairnPrimaryButton(
                            onClick = { revealRememberAnswer = true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text("Reveal what to remember") }
                    } else {
                        CairnSunkenBox(borderColor = style.ember.copy(alpha = 0.45f)) {
                            Text("What to Remember", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.emberText)
                            Text(answerLine, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                            if (rc?.whyItMatters?.isNotBlank() == true) {
                                Text("Why it matters: ${rc.whyItMatters}", style = MaterialTheme.typography.bodySmall, color = style.text2)
                            }
                            if (rc?.personalExample?.isNotBlank() == true) {
                                Text("Personal example: ${rc.personalExample}", style = MaterialTheme.typography.bodySmall, color = style.text2)
                            }
                        }
                        Text("How did it hold up?", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("again" to "Again", "hard" to "Hard", "good" to "Good", "easy" to "Easy").forEach { (g, lbl) ->
                                CairnSecondaryButton(
                                    onClick = {
                                        onGradeRememberCard(g)
                                        revealRememberAnswer = false
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text(lbl, style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                        rc?.nextReviewDate?.let { due ->
                            Text(
                                text = "Next gentle refresh: $due (${rc.reviewCount}× refreshed)",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = CairnMonoFamily,
                                color = style.text2
                            )
                        }
                    }
                }
            }
        }

        // 4b. Recipe (Prep-first & Ingredients separate from Cooking sequence + scale + cues beside steps)
        guide.recipe?.takeIf { guide.shape == FieldbookShapeIds.RECIPE }?.let { rec ->
            item(key = "guide_recipe_${guide.id}") {
                CairnCard(borderColor = style.categoryPalette("health").border) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            CairnSectionTitle(
                                title = "Prep & Ingredients",
                                subtitle = "${rec.servings.ifBlank { "Flexible" }} · ${rec.prepMinutes}m prep · ${rec.cookMinutes}m cook",
                                categoryKey = "health",
                                icon = CairnIcons.Utensils
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(0.5 to "½×", 1.0 to "1×", 2.0 to "2×").forEach { (mult, lbl) ->
                                CairnSelectChip(
                                    label = lbl,
                                    selected = recipeMultiplier == mult,
                                    onClick = { recipeMultiplier = mult },
                                    isEmberHighlight = true
                                )
                            }
                        }
                    }

                    if (rec.equipment.isNotEmpty()) {
                        Text("Equipment: ${rec.equipment.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = style.text2)
                    }

                    if (rec.prepFirstSteps.isNotEmpty()) {
                        CairnSunkenBox(borderColor = style.ember.copy(alpha = 0.4f)) {
                            Text("Prep First Before Heat", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.emberText)
                            rec.prepFirstSteps.forEach { p ->
                                Text("• $p", style = MaterialTheme.typography.bodySmall, color = style.text)
                            }
                        }
                    }

                    if (rec.ingredients.isNotEmpty()) {
                        Text("Ingredients", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                        rec.ingredients.forEachIndexed { idx, ing ->
                            val ingKey = ing.id.ifBlank { "ing_$idx" }
                            val isChecked = ingKey in checkedIngredients
                            val scaledAmount = FieldbookEngine.computeIngredientScaledAmount(ing.amount, recipeMultiplier)
                            val line = listOf(scaledAmount, ing.unit, ing.name).filter { it.isNotBlank() }.joinToString(" ")
                            CairnSunkenBox(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(style.controlCorner))
                                    .toggleable(
                                        value = isChecked,
                                        role = Role.Checkbox,
                                        onValueChange = {
                                            checkedIngredients = if (isChecked) checkedIngredients - ingKey else checkedIngredients + ingKey
                                        }
                                    )
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = null,
                                        colors = CheckboxDefaults.colors(checkedColor = style.ember)
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = line + if (ing.optional) " (optional)" else "",
                                            fontWeight = FontWeight.Medium,
                                            style = MaterialTheme.typography.bodySmall,
                                            textDecoration = if (isChecked) TextDecoration.LineThrough else null,
                                            color = if (isChecked) style.text2 else style.text
                                        )
                                        if (ing.prepFirstNote.isNotBlank()) {
                                            Text("Prep: ${ing.prepFirstNote}", style = MaterialTheme.typography.labelSmall, color = style.text2)
                                        }
                                        if (ing.substitution.isNotBlank()) {
                                            Text("Sub: ${ing.substitution}", style = MaterialTheme.typography.labelSmall, color = style.emberText)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (rec.heatAndTiming.isNotBlank()) {
                        CairnSunkenBox {
                            Text("Heat & Timing", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                            Text(rec.heatAndTiming, style = MaterialTheme.typography.bodySmall, color = style.text)
                        }
                    }
                    if (rec.sensoryCues.isNotEmpty()) {
                        Text("Sensory Cues", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                        rec.sensoryCues.forEach { cue -> Text("• $cue", style = MaterialTheme.typography.bodySmall, color = style.text2) }
                    }
                    if (rec.substitutions.isNotEmpty()) {
                        Text("Substitutions", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                        rec.substitutions.forEach { sub -> Text("• $sub", style = MaterialTheme.typography.bodySmall, color = style.text2) }
                    }
                    if (rec.storageNotes.isNotBlank()) {
                        Text("Storage & reheating: ${rec.storageNotes}", style = MaterialTheme.typography.bodySmall, color = style.text2)
                    }
                }
            }
        }

        // 4c. Situation Guide (Say Aloud vs Private Prep + Before/During/After + Rehearsal)
        guide.situation?.takeIf { guide.shape == FieldbookShapeIds.SITUATION_GUIDE }?.let { sit ->
            item(key = "guide_situation_${guide.id}") {
                CairnCard(borderColor = style.categoryPalette("relationships").border) {
                    if (sit.intention.isNotBlank()) {
                        CairnSunkenBox(borderColor = style.lineStrong) {
                            Text("Your Intention", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                            Text(sit.intention, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = style.text)
                        }
                    }

                    if (sit.sayAloudPhrases.isNotEmpty()) {
                        CairnSunkenBox(borderColor = style.ember.copy(alpha = 0.55f)) {
                            Text("Words to Say Aloud", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.emberText)
                            sit.sayAloudPhrases.forEach { phrase ->
                                Text("“$phrase”", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = style.text)
                            }
                        }
                    }

                    if (sit.privatePrepNotes.isNotBlank()) {
                        CairnSecondaryButton(
                            onClick = { showPrivatePrep = !showPrivatePrep },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text(if (showPrivatePrep) "Hide Private Prep Notes" else "Show Private Prep Notes (eyes only)")
                        }
                        if (showPrivatePrep) {
                            CairnSunkenBox {
                                Text("Private Prep (Eyes Only)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                                Text(sit.privatePrepNotes, style = MaterialTheme.typography.bodySmall, color = style.text)
                            }
                        }
                    }

                    CairnSecondaryButton(
                        onClick = { showRehearsal = !showRehearsal },
                        isActive = showRehearsal,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text(if (showRehearsal) "Close Pre-Event Rehearsal" else "Gentle Pre-Event Rehearsal")
                    }
                    if (showRehearsal) {
                        CairnSunkenBox(borderColor = style.ember.copy(alpha = 0.5f)) {
                            Text("Calm Rehearsal", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.emberText)
                            Text("1. Take one slow breath and notice your shoulders.", style = MaterialTheme.typography.bodySmall, color = style.text)
                            if (sit.intention.isNotBlank()) {
                                Text("2. Anchor intention: ${sit.intention}", style = MaterialTheme.typography.bodySmall, color = style.text)
                            }
                            sit.sayAloudPhrases.firstOrNull()?.let { firstLine ->
                                Text("3. Try saying quietly: “$firstLine”", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = style.emberText)
                            }
                        }
                    }

                    if (sit.whatToNotice.isNotEmpty()) {
                        Text("What to Notice", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.emberText)
                        sit.whatToNotice.forEach { n -> Text("• $n", style = MaterialTheme.typography.bodySmall, color = style.text) }
                    }
                    if (sit.beforeSteps.isNotEmpty()) {
                        Text("Before", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                        sit.beforeSteps.forEach { b -> Text("• $b", style = MaterialTheme.typography.bodySmall, color = style.text) }
                    }
                    if (sit.duringSteps.isNotEmpty()) {
                        Text("During", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                        sit.duringSteps.forEach { d -> Text("• $d", style = MaterialTheme.typography.bodySmall, color = style.text) }
                    }
                    if (sit.afterSteps.isNotEmpty()) {
                        Text("After", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                        sit.afterSteps.forEach { a -> Text("• $a", style = MaterialTheme.typography.bodySmall, color = style.text) }
                    }
                    if (sit.questionsToAsk.isNotEmpty()) {
                        Text("Helpful Questions", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                        sit.questionsToAsk.forEach { q -> Text("• $q", style = MaterialTheme.typography.bodySmall, color = style.text) }
                    }
                    if (sit.avoidList.isNotEmpty()) {
                        Text("Avoid", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.warn)
                        sit.avoidList.forEach { a -> Text("• $a", style = MaterialTheme.typography.bodySmall, color = style.text2) }
                    }
                    if (sit.boundaryOrExit.isNotBlank()) {
                        Text("Boundary / calm exit: ${sit.boundaryOrExit}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = style.text)
                    }
                    if (sit.unsureBranch.isNotBlank()) {
                        Text("If unsure: ${sit.unsureBranch}", style = MaterialTheme.typography.bodySmall, color = style.emberText)
                    }
                }
            }
        }

        // 4d. Decision Guide (Interactive Branch Walker with explicit Other & I'm not sure)
        guide.decision?.takeIf { guide.shape == FieldbookShapeIds.DECISION_GUIDE }?.let { dec ->
            item(key = "guide_decision_${guide.id}") {
                CairnCard(borderColor = style.categoryPalette("deep-work").border) {
                    if (dec.question.isNotBlank()) {
                        Text(dec.question, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                    }
                    if (dec.signsToPause.isNotEmpty()) {
                        CairnSunkenBox(borderColor = style.warn) {
                            Text("Signs to Pause First", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.warn)
                            dec.signsToPause.forEach { s -> Text("• $s", style = MaterialTheme.typography.bodySmall, color = style.text) }
                        }
                    }

                    Text("Tap What Fits Right Now", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.emberText)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        dec.branches.forEach { br ->
                            val bid = br.id.ifBlank { br.conditionLabel }
                            CairnSelectChip(
                                label = br.conditionLabel.ifBlank { "Option" },
                                selected = selectedDecisionBranch == bid,
                                onClick = { selectedDecisionBranch = bid },
                                isEmberHighlight = true
                            )
                        }
                        CairnSelectChip(
                            label = "Other",
                            selected = selectedDecisionBranch == "__other__",
                            onClick = { selectedDecisionBranch = "__other__" },
                            isEmberHighlight = true
                        )
                        CairnSelectChip(
                            label = "I'm not sure",
                            selected = selectedDecisionBranch == "__unsure__",
                            onClick = { selectedDecisionBranch = "__unsure__" },
                            isEmberHighlight = true
                        )
                    }

                    when (selectedDecisionBranch) {
                        null -> {
                            dec.branches.forEach { br ->
                                CairnSunkenBox {
                                    Text("If: ${br.conditionLabel}", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall, color = style.emberText)
                                    Text("-> ${br.chosenPath}", style = MaterialTheme.typography.bodySmall, color = style.text)
                                    if (br.consequences.isNotBlank()) {
                                        Text("Expect: ${br.consequences}", style = MaterialTheme.typography.labelSmall, color = style.text2)
                                    }
                                    br.subGuideId?.let { childId ->
                                        CairnSecondaryButton(
                                            onClick = { onOpenLinkedGuide(childId) },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("Open linked guide", style = MaterialTheme.typography.labelSmall) }
                                    }
                                }
                            }
                        }
                        "__other__" -> {
                            CairnSunkenBox(borderColor = style.lineStrong) {
                                Text("Other Path", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                                Text(
                                    text = dec.otherPathNote.ifBlank { "None of the listed conditions fit cleanly — pause, write what is different below, or look at your linked context before committing." },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text
                                )
                            }
                        }
                        "__unsure__" -> {
                            CairnSunkenBox(borderColor = style.ember.copy(alpha = 0.55f)) {
                                Text("If Not Sure", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.emberText)
                                Text(
                                    text = dec.unsurePathNote.ifBlank { "You do not have to decide right this second. Ask for a time window, check the signs to pause above, or gather one missing fact first." },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text
                                )
                            }
                        }
                        else -> {
                            val activeBr = dec.branches.firstOrNull { (it.id.ifBlank { it.conditionLabel }) == selectedDecisionBranch }
                            activeBr?.let { br ->
                                CairnSunkenBox(borderColor = style.ember) {
                                    Text("Suggested Path", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.emberText)
                                    Text(br.chosenPath, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                                    if (br.consequences.isNotBlank()) {
                                        Text("Likely consequence: ${br.consequences}", style = MaterialTheme.typography.bodySmall, color = style.text2)
                                    }
                                    br.subGuideId?.let { childId ->
                                        CairnSecondaryButton(
                                            onClick = { onOpenLinkedGuide(childId) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("Open linked guide") }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = style.line)
                    Text("Chosen Outcome (Optional)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                    OutlinedTextField(
                        value = decisionOutcomeInput,
                        onValueChange = { decisionOutcomeInput = it },
                        label = { Text("What did you choose and why?") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    CairnSecondaryButton(
                        onClick = { onUpdateDecisionOutcome(selectedDecisionBranch, decisionOutcomeInput) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Save Decision Note") }
                }
            }
        }

        // 4e. Troubleshooting Guide (Checkable Safe Checks + Symptom Matcher + Prominent Stop Conditions)
        guide.troubleshoot?.takeIf { guide.shape == FieldbookShapeIds.TROUBLESHOOTING_GUIDE }?.let { ts ->
            item(key = "guide_troubleshoot_${guide.id}") {
                CairnCard(borderColor = style.categoryPalette("systems").border) {
                    if (ts.firstSafeChecks.isNotEmpty()) {
                        CairnSunkenBox(borderColor = style.ember) {
                            Text("First Safe Checks", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.emberText)
                            ts.firstSafeChecks.forEachIndexed { idx, chk ->
                                val isDone = idx in checkedSafeChecks
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .toggleable(
                                            value = isDone,
                                            role = Role.Checkbox,
                                            onValueChange = {
                                                checkedSafeChecks = if (isDone) checkedSafeChecks - idx else checkedSafeChecks + idx
                                            }
                                        ),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(checked = isDone, onCheckedChange = null, colors = CheckboxDefaults.colors(checkedColor = style.ember))
                                    Text("${idx + 1}. $chk", style = MaterialTheme.typography.bodySmall, color = if (isDone) style.text2 else style.text)
                                }
                            }
                        }
                    }

                    if (ts.causes.isNotEmpty()) {
                        Text("What Symptom Matches?", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            CairnSelectChip(label = "Show all", selected = selectedSymptomIdx < 0, onClick = { selectedSymptomIdx = -1 }, isEmberHighlight = true)
                            ts.causes.forEachIndexed { idx, c ->
                                CairnSelectChip(
                                    label = c.symptom.take(28),
                                    selected = selectedSymptomIdx == idx,
                                    onClick = { selectedSymptomIdx = idx },
                                    isEmberHighlight = true
                                )
                            }
                        }
                        val shownCauses = if (selectedSymptomIdx in ts.causes.indices) listOf(ts.causes[selectedSymptomIdx]) else ts.causes
                        shownCauses.forEach { c ->
                            CairnSunkenBox {
                                Text(c.symptom, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall, color = style.text)
                                Text("Likely cause: ${c.likelyCause}", style = MaterialTheme.typography.labelSmall, color = style.emberText)
                                c.fixSteps.forEach { fs -> Text("• $fs", style = MaterialTheme.typography.bodySmall, color = style.text2) }
                                c.subGuideId?.let { childId ->
                                    CairnSecondaryButton(
                                        onClick = { onOpenLinkedGuide(childId) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) { Text("Open linked fix guide", style = MaterialTheme.typography.labelSmall) }
                                }
                            }
                        }
                    }

                    if (ts.stopConditions.isNotEmpty()) {
                        CairnSunkenBox(borderColor = style.danger) {
                            Text("Stop Conditions", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.danger)
                            ts.stopConditions.forEach { st -> Text("• $st", style = MaterialTheme.typography.bodySmall, color = style.text) }
                        }
                    }
                    if (ts.whenToAskHelp.isNotBlank()) {
                        Text("When to ask for help: ${ts.whenToAskHelp}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = style.text)
                    }
                }
            }
        }

        // 4f. Skill Path (Warm Connected Milestones + Own Written Evidence, zero mastery % claim)
        guide.skillPath?.takeIf { guide.shape == FieldbookShapeIds.SKILL_PATH }?.let { sp ->
            item(key = "guide_skillpath_${guide.id}") {
                CairnCard(borderColor = style.categoryPalette("learning").border) {
                    CairnSectionTitle(
                        title = "Skill Practice Path",
                        categoryKey = "learning",
                        icon = CairnIcons.TrendingUp
                    )
                    if (sp.whyItMatters.isNotBlank()) {
                        Text("Why it matters: ${sp.whyItMatters}", style = MaterialTheme.typography.bodySmall, color = style.text)
                    }
                    if (sp.currentComfort.isNotBlank()) {
                        Text("Current comfort: ${sp.currentComfort}", style = MaterialTheme.typography.bodySmall, color = style.text2)
                    }
                    if (sp.milestones.isNotEmpty()) {
                        Text("Milestones (Tap as You Practise)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                        sp.milestones.forEachIndexed { idx, ms ->
                            val isHit = idx in sp.completedMilestoneIndices
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(style.smallCorner))
                                    .toggleable(
                                        value = isHit,
                                        role = Role.Checkbox,
                                        onValueChange = { onToggleMilestone(idx) }
                                    )
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (isHit) style.ember else style.surfaceSunken)
                                        .border(1.5.dp, if (isHit) style.ember else style.lineStrong, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isHit) {
                                        Icon(CairnIcons.Check, contentDescription = null, tint = style.onEmber, modifier = Modifier.size(13.dp))
                                    }
                                }
                                Text(
                                    text = ms,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isHit) FontWeight.SemiBold else FontWeight.Normal,
                                    color = style.text
                                )
                            }
                        }
                    }
                    if (sp.practiceRepsHint.isNotBlank()) {
                        Text("Practice rhythm: ${sp.practiceRepsHint}", style = MaterialTheme.typography.bodySmall, color = style.text2)
                    }
                    if (sp.selfCheckQuestion.isNotBlank()) {
                        CairnSunkenBox {
                            Text("Feedback Check", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                            Text(sp.selfCheckQuestion, style = MaterialTheme.typography.bodySmall, color = style.text)
                        }
                    }
                    if (sp.examples.isNotEmpty()) {
                        Text("Examples", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                        sp.examples.forEach { ex -> Text("• $ex", style = MaterialTheme.typography.bodySmall, color = style.text2) }
                    }
                    HorizontalDivider(color = style.line)
                    Text("Your Evidence of Progress", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.emberText)
                    sp.progressEvidenceNotes.forEach { evNote ->
                        CairnSunkenBox { Text(evNote, style = MaterialTheme.typography.bodySmall, color = style.text) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = skillEvidenceInput,
                            onValueChange = { skillEvidenceInput = it },
                            label = { Text("What changed in real life?") },
                            modifier = Modifier.weight(1f)
                        )
                        CairnSecondaryButton(
                            onClick = {
                                if (skillEvidenceInput.isNotBlank()) {
                                    onAddSkillEvidence(skillEvidenceInput)
                                    skillEvidenceInput = ""
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Add") }
                    }
                }
            }
        }

        // 4g. Reference Guide (Core Info, Definitions, Examples, Exceptions)
        guide.referenceGuide?.takeIf { guide.shape == FieldbookShapeIds.REFERENCE_GUIDE }?.let { rg ->
            item(key = "guide_reference_${guide.id}") {
                CairnCard(borderColor = style.categoryPalette("learning").border) {
                    CairnSectionTitle(
                        title = "Reference Structure",
                        categoryKey = "learning",
                        icon = CairnIcons.BookOpen
                    )
                    if (rg.coreInfo.isNotBlank()) {
                        CairnSunkenBox(borderColor = style.lineStrong) {
                            Text("Core Information", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                            Text(rg.coreInfo, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = style.text)
                        }
                    }
                    if (rg.definitions.isNotEmpty()) {
                        Text("Definitions", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                        rg.definitions.forEach { d -> Text("• $d", style = MaterialTheme.typography.bodySmall, color = style.text) }
                    }
                    if (rg.examples.isNotEmpty()) {
                        Text("Examples", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                        rg.examples.forEach { ex -> Text("• $ex", style = MaterialTheme.typography.bodySmall, color = style.text) }
                    }
                    if (rg.exceptions.isNotEmpty()) {
                        CairnSunkenBox(borderColor = style.warn) {
                            Text("Exceptions & Boundaries", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.warn)
                            rg.exceptions.forEach { exc -> Text("• $exc", style = MaterialTheme.typography.bodySmall, color = style.text) }
                        }
                    }
                }
            }
        }

        // 4h. Project Guide (Outcome, Phases with linked guides, Dependencies, Checkpoints)
        guide.projectGuide?.takeIf { guide.shape == FieldbookShapeIds.PROJECT_GUIDE }?.let { pg ->
            item(key = "guide_project_${guide.id}") {
                CairnCard(borderColor = style.categoryPalette("deep-work").border) {
                    CairnSectionTitle(
                        title = "Project Map",
                        categoryKey = "deep-work",
                        icon = CairnIcons.Compass
                    )
                    if (pg.outcome.isNotBlank()) {
                        CairnSunkenBox {
                            Text("Outcome", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                            Text(pg.outcome, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = style.text)
                        }
                    }
                    if (pg.dependencies.isNotEmpty()) {
                        Text("Dependencies", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                        pg.dependencies.forEach { dep -> Text("• $dep", style = MaterialTheme.typography.bodySmall, color = style.text2) }
                    }
                    if (pg.phases.isNotEmpty()) {
                        Text("Phases", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                        pg.phases.forEachIndexed { idx, ph ->
                            CairnSunkenBox(borderColor = if (ph.done) style.ember.copy(alpha = 0.5f) else style.line) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .toggleable(
                                            value = ph.done,
                                            role = Role.Checkbox,
                                            onValueChange = { onToggleProjectPhaseDone(ph.id) }
                                        ),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(checked = ph.done, onCheckedChange = null, colors = CheckboxDefaults.colors(checkedColor = style.ember))
                                    Text("${idx + 1}. ${ph.title}", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall, color = style.text)
                                }
                                if (ph.dependencyNote.isNotBlank()) {
                                    Text("Depends on: ${ph.dependencyNote}", style = MaterialTheme.typography.labelSmall, color = style.text2)
                                }
                                if (ph.checkpoint.isNotBlank()) {
                                    Text("Checkpoint: ${ph.checkpoint}", style = MaterialTheme.typography.labelSmall, color = style.emberText)
                                }
                                if (ph.linkedGuideIds.isNotEmpty()) {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ph.linkedGuideIds.forEach { gid ->
                                            val linkedTitle = allGuides.firstOrNull { it.id == gid }?.title ?: "Linked guide"
                                            CairnSecondaryButton(
                                                onClick = { onOpenLinkedGuide(gid) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) { Text(linkedTitle, style = MaterialTheme.typography.labelSmall) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (pg.checkpoints.isNotEmpty()) {
                        Text("Project Checkpoints", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                        pg.checkpoints.forEachIndexed { idx, cp ->
                            val hit = idx in pg.completedCheckpoints
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .toggleable(value = hit, role = Role.Checkbox, onValueChange = { onToggleProjectCheckpoint(idx) }),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = hit, onCheckedChange = null, colors = CheckboxDefaults.colors(checkedColor = style.ember))
                                Text(cp, style = MaterialTheme.typography.bodySmall, color = style.text)
                            }
                        }
                    }
                    if (!pg.reviewDate.isNullOrBlank()) {
                        Text("Review date: ${pg.reviewDate}", style = MaterialTheme.typography.labelSmall, fontFamily = CairnMonoFamily, color = style.text2)
                    }
                }
            }
        }

        // 4i. Grouped or Flat Checklist (persisted offline completion + Reset button)
        if (guide.checklistGroups.isNotEmpty() || guide.checklistItems.isNotEmpty()) {
            item(key = "guide_checklist_${guide.id}") {
                CairnCard(borderColor = style.categoryPalette("systems").border) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CairnSectionTitle(
                            title = "Checklist (Any Order)",
                            categoryKey = "systems",
                            icon = CairnIcons.CheckCircle2,
                            modifier = Modifier.weight(1f)
                        )
                        if (guide.checkedChecklistKeys.isNotEmpty()) {
                            CairnSecondaryButton(
                                onClick = onResetChecklist,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Reset checks", style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                    if (guide.checklistGroups.isNotEmpty()) {
                        guide.checklistGroups.forEachIndexed { gIdx, grp ->
                            if (grp.groupTitle.isNotBlank()) {
                                Text(grp.groupTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                            }
                            grp.items.forEachIndexed { iIdx, itemText ->
                                val key = "grp_${gIdx}_$iIdx"
                                val isDone = key in guide.checkedChecklistKeys
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(style.smallCorner))
                                        .toggleable(value = isDone, role = Role.Checkbox, onValueChange = { onToggleChecklistKey(key) }),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(checked = isDone, onCheckedChange = null, colors = CheckboxDefaults.colors(checkedColor = style.ember))
                                    Text(
                                        text = itemText,
                                        style = MaterialTheme.typography.bodySmall,
                                        textDecoration = if (isDone) TextDecoration.LineThrough else null,
                                        color = if (isDone) style.text2 else style.text
                                    )
                                }
                            }
                        }
                    } else {
                        guide.checklistItems.forEachIndexed { idx, itemText ->
                            val key = "item_$idx"
                            val isDone = key in guide.checkedChecklistKeys
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(style.smallCorner))
                                    .toggleable(value = isDone, role = Role.Checkbox, onValueChange = { onToggleChecklistKey(key) }),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = isDone, onCheckedChange = null, colors = CheckboxDefaults.colors(checkedColor = style.ember))
                                Text(
                                    text = itemText,
                                    style = MaterialTheme.typography.bodySmall,
                                    textDecoration = if (isDone) TextDecoration.LineThrough else null,
                                    color = if (isDone) style.text2 else style.text
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4j. Ordered Steps (with adjacent heat/timing/sensory cues & sub-guide jumps)
        if (guide.steps.isNotEmpty()) {
            item(key = "guide_steps_${guide.id}") {
                CairnCard(borderColor = style.categoryPalette("deep-work").border) {
                    CairnSectionTitle(
                        title = if (guide.shape == FieldbookShapeIds.RECIPE) "Cooking Sequence" else "Steps",
                        categoryKey = "deep-work",
                        icon = CairnIcons.Layers,
                        badgeText = "${guide.steps.size}"
                    )
                    guide.steps.forEachIndexed { idx, st ->
                        CairnSunkenBox {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${idx + 1}. ${st.title}", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall, color = style.text, modifier = Modifier.weight(1f))
                                st.estimatedSeconds?.takeIf { it > 0 }?.let { sec ->
                                    val m = sec / 60
                                    val s = sec % 60
                                    val label = if (m > 0) "${m}m ${s}s" else "${s}s"
                                    Text(label, style = MaterialTheme.typography.labelSmall, fontFamily = CairnMonoFamily, color = style.emberText)
                                }
                            }
                            if (st.detail.isNotBlank()) Text(st.detail, style = MaterialTheme.typography.bodySmall, color = style.text2)
                            if (st.sensoryCue.isNotBlank()) Text("Notice: ${st.sensoryCue}", style = MaterialTheme.typography.labelSmall, color = style.emberText)
                            if (st.warningNote.isNotBlank()) Text("Caution: ${st.warningNote}", style = MaterialTheme.typography.labelSmall, color = style.warn)
                            st.subGuideId?.let { childId ->
                                val childTitle = allGuides.firstOrNull { it.id == childId }?.title ?: "Linked guide"
                                CairnSecondaryButton(
                                    onClick = { onOpenLinkedGuide(childId) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("Contains: $childTitle", style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                    }
                }
            }
        }

        if (guide.referenceNotes.isNotBlank()) {
            item(key = "guide_notes_${guide.id}") {
                CairnCard {
                    CairnSectionTitle(
                        title = "Notes & Details",
                        categoryKey = "rest",
                        icon = CairnIcons.FileText
                    )
                    Text(guide.referenceNotes, style = MaterialTheme.typography.bodySmall, color = style.text)
                }
            }
        }

        // 5. Linked Reusable Sub-Guides (by reference — never copied)
        if (linkedGuides.isNotEmpty()) {
            item(key = "guide_linked_${guide.id}") {
                CairnCard(borderColor = style.categoryPalette("learning").border) {
                    CairnSectionTitle(
                        title = "Reusable Linked Guides",
                        subtitle = "Linked by reference — edits to the original guide update automatically here.",
                        categoryKey = "learning",
                        icon = CairnIcons.Link2
                    )
                    linkedGuides.forEach { child ->
                        CairnSunkenBox(
                            modifier = Modifier
                                .clip(RoundedCornerShape(style.smallCorner))
                                .clickable(role = Role.Button) { onOpenLinkedGuide(child.id) }
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    FieldbookTypeStamp(shapeId = child.shape, size = 30.dp)
                                    Text(child.title, fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodySmall, color = style.text)
                                }
                                Text("Open", style = MaterialTheme.typography.labelSmall, color = style.emberText)
                            }
                        }
                    }
                }
            }
        }

        // 6. Private "Used in real life" Trail & Across Cairn Links
        item(key = "guide_trail_${guide.id}") {
            CairnCard(borderColor = style.categoryPalette("relationships").border) {
                CairnSectionTitle(
                    title = "Used in Real Life",
                    categoryKey = "relationships",
                    icon = CairnIcons.Sparkles
                )
                Text(evidence.headline, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = style.text)

                if (guideUseLogs.isNotEmpty()) {
                    guideUseLogs.take(4).forEach { log ->
                        val note = log.whatWorked.ifBlank { log.whatToChangeNextTime }.ifBlank { log.whatNoticed }
                        CairnSunkenBox {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(log.outcome.replace('_', ' ').replaceFirstChar { it.uppercaseChar() }, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = style.emberText)
                                Text(log.dateStr, style = MaterialTheme.typography.labelSmall, fontFamily = CairnMonoFamily, color = style.text3)
                            }
                            if (note.isNotBlank()) {
                                Text(note, style = MaterialTheme.typography.bodySmall, color = style.text)
                            }
                        }
                    }
                }

                if (linkedBlocks.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(style.smallCorner))
                            .clickable(role = Role.Button, onClick = onOpenTimeBlocking)
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = "${linkedBlocks.size} linked Time Block(s) · tap to open schedule",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.emberText
                        )
                    }
                }

                if (linkedSkills.isNotEmpty() || linkedPathways.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        linkedSkills.forEach { sk -> CairnTagBadge(text = "Skill: ${sk.n}", isEmber = true) }
                        linkedPathways.forEach { bp -> CairnTagBadge(text = "Becoming: ${bp.domainName}", isEmber = true) }
                    }
                }

                HorizontalDivider(color = style.line)
                CairnSectionTitle(
                    title = "Connect Across Cairn",
                    categoryKey = "systems",
                    icon = CairnIcons.Link2
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CairnSecondaryButton(onClick = onScheduleBlock, modifier = Modifier.heightIn(min = 48.dp)) { Text("Schedule Block") }
                    CairnSecondaryButton(onClick = onOpenReflect, modifier = Modifier.heightIn(min = 48.dp)) { Text("Reflect in Journal") }
                    if (linkedPathways.isNotEmpty()) {
                        CairnSecondaryButton(onClick = onOpenBecoming, modifier = Modifier.heightIn(min = 48.dp)) { Text("Open Becoming") }
                    }
                    if (guide.linkedLearnedItemIds.isEmpty()) {
                        CairnSecondaryButton(onClick = onCreateLearnedCard, modifier = Modifier.heightIn(min = 48.dp)) { Text("Send to Things I Learned") }
                    } else {
                        CairnSecondaryButton(onClick = onOpenThingsLearned, modifier = Modifier.heightIn(min = 48.dp)) { Text("Open Things I Learned") }
                    }
                    if (guide.linkedFeynmanTopicIds.isEmpty()) {
                        CairnSecondaryButton(onClick = onCreateFeynmanTopic, modifier = Modifier.heightIn(min = 48.dp)) { Text("Practise in Feynman Recall") }
                    } else {
                        CairnSecondaryButton(onClick = onOpenFeynman, modifier = Modifier.heightIn(min = 48.dp)) { Text("Open Feynman Recall") }
                    }
                }

                Text(
                    text = if (guide.reminder.mode == "none") "Keep fresh: Off"
                    else "Keep fresh: ${guide.reminder.mode.replace('_', ' ')} (${guide.reminder.reviewBehavior.replace('_', ' ')})",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = CairnMonoFamily,
                    color = style.text2
                )
            }
        }
    }
}

@Composable
private fun FieldbookStepByStepView(
    guide: FieldbookGuide,
    allGuides: List<FieldbookGuide>,
    linkedTimeBlockId: String?,
    onUpdateStep: (Int) -> Unit,
    onPauseAndExit: () -> Unit,
    onFinish: () -> Unit,
    onOpenSubGuide: (String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val steps = remember(allGuides, guide) { FieldbookEngine.buildStepSequence(allGuides, guide) }
    var currentIdx by rememberSaveable(guide.id) { mutableIntStateOf(guide.lastStepIndex.coerceIn(0, max(0, steps.size - 1))) }
    val active = steps.getOrNull(currentIdx) ?: steps.firstOrNull()
    if (active == null) {
        CairnCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "No steps available for this guide yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = style.text2
                )
                CairnSecondaryButton(
                    onClick = onPauseAndExit,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Back to Guide")
                }
            }
        }
        return
    }

    var timerSecondsRemaining by remember(active.step.id) {
        mutableIntStateOf(active.step.estimatedSeconds ?: 0)
    }
    var timerRunning by remember(active.step.id) { mutableStateOf(false) }

    LaunchedEffect(timerRunning, active.step.id) {
        while (timerRunning && timerSecondsRemaining > 0) {
            delay(1000L)
            timerSecondsRemaining--
        }
        if (timerSecondsRemaining <= 0) {
            timerRunning = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (linkedTimeBlockId != null) "Time Block Step Focus" else "Step by Step",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = style.emberText
                )
                Text(
                    text = guide.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
            }
            CairnSecondaryButton(
                onClick = {
                    onUpdateStep(currentIdx)
                    onPauseAndExit()
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Pause") }
        }

        CairnProgressTrack(
            progress = ((currentIdx + 1).toFloat() / steps.size.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f),
            indicatorColor = style.ember,
            trackColor = style.lineStrong,
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = "Step ${currentIdx + 1} of ${steps.size}" +
                if (active.isFromSubGuide) " · From linked guide '${active.ownerGuideTitle}'" else "",
            style = MaterialTheme.typography.labelMedium,
            fontFamily = CairnMonoFamily,
            color = style.emberText,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )

        // Allow non-locked step jumping when order isn't strictly locked
        if (steps.size in 2..8 && !active.step.orderRequired) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(steps.indices.toList(), key = { "jmp_$it" }) { idx ->
                    CairnSelectChip(
                        label = "${idx + 1}",
                        selected = idx == currentIdx,
                        onClick = {
                            currentIdx = idx
                            onUpdateStep(idx)
                        },
                        isEmberHighlight = true
                    )
                }
            }
        }

        CairnCard(borderColor = style.ember.copy(alpha = 0.45f)) {
            if (!active.step.orderRequired) {
                Text("Flexible order · Can jump any step", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium, color = style.text2)
            }
            Text(
                text = active.step.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = style.text
            )
            if (active.step.detail.isNotBlank()) {
                Text(
                    text = active.step.detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = style.text
                )
            }
            if (guide.shape == FieldbookShapeIds.RECIPE && !guide.recipe?.heatAndTiming.isNullOrBlank()) {
                CairnSunkenBox {
                    Text("Heat & Timing", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                    Text(guide.recipe?.heatAndTiming.orEmpty(), style = MaterialTheme.typography.bodySmall, color = style.text2)
                }
            }
            if (active.step.sensoryCue.isNotBlank()) {
                CairnSunkenBox(borderColor = style.ember.copy(alpha = 0.4f)) {
                    Text("What to Notice", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.emberText)
                    Text(active.step.sensoryCue, style = MaterialTheme.typography.bodySmall, color = style.text)
                }
            }
            if (active.step.warningNote.isNotBlank()) {
                CairnSunkenBox(borderColor = style.warn) {
                    Text("Care Note", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.warn)
                    Text(active.step.warningNote, style = MaterialTheme.typography.bodySmall, color = style.text)
                }
            }

            if ((active.step.estimatedSeconds ?: 0) > 0) {
                val mins = timerSecondsRemaining / 60
                val secs = timerSecondsRemaining % 60
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "%d:%02d cue".format(Locale.US, mins, secs),
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = CairnMonoFamily,
                        color = style.text
                    )
                    CairnSecondaryButton(
                        onClick = { timerRunning = !timerRunning },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text(if (timerRunning) "Pause timer" else "Start timer") }
                }
            }

            active.step.subGuideId?.let { childId ->
                CairnSecondaryButton(
                    onClick = { onOpenSubGuide(childId) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("Run Linked Guide Here") }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            CairnSecondaryButton(
                onClick = {
                    val prev = (currentIdx - 1).coerceAtLeast(0)
                    currentIdx = prev
                    onUpdateStep(prev)
                },
                enabled = currentIdx > 0,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) { Text("Previous") }

            if (currentIdx < steps.lastIndex) {
                CairnPrimaryButton(
                    onClick = {
                        val next = currentIdx + 1
                        currentIdx = next
                        onUpdateStep(next)
                    },
                    modifier = Modifier.weight(1.2f).heightIn(min = 48.dp)
                ) { Text("Next Step") }
            } else {
                CairnPrimaryButton(
                    onClick = onFinish,
                    modifier = Modifier.weight(1.2f).heightIn(min = 48.dp)
                ) { Text("Finish & Log") }
            }
        }
    }
}
