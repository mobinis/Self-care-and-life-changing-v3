package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.selfcarehero.nativeapp.domain.CaptureStatus
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.VaultResourceStatusFilter
import com.selfcarehero.nativeapp.domain.VaultResourceType
import com.selfcarehero.nativeapp.domain.VaultSection
import com.selfcarehero.nativeapp.domain.VaultWorkspaceEngine
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.CairnBannerTone
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnStatusBanner
import com.selfcarehero.nativeapp.ui.components.ScreenSecurityEffect
import com.selfcarehero.nativeapp.ui.openFieldbook
import com.selfcarehero.nativeapp.ui.openResourceCapture
import com.selfcarehero.nativeapp.ui.practiceEnglishPlaybook
import com.selfcarehero.nativeapp.ui.selectClxPackage
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle

/**
 * Reconstructed Vault workspace organizing Cairn's five personal-information areas
 * without duplicating storage or bypassing existing PIN/biometric locks:
 * - Journal & Reflections (privacy-redacted counts only; unlocks solely in ReflectScreen)
 * - Notes & Knowledge (Fieldbook, Things I Learned, book quotes, explorations)
 * - Life Records (Life Atlas canonical summary; no fabricated categories)
 * - Mind Map & Knowledge Structure (roots, active nodes, preserved relationships)
 * - Saved Resources (same canonical Library/Courses/.clx/Video/Exploration records as Learn)
 *
 * Intentionally excludes global search (handled in a separate implementation).
 */
@Composable
fun VaultHubScreen(
    viewModel: SanctuaryViewModel,
    onNavigate: (SanctuaryRoute) -> Unit,
    onNavigateGrowth: (GrowthHub) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val appState by viewModel.appState.collectAsState()
    val prefs by viewModel.prefs.collectAsState()
    val isUnlocked by viewModel.isUnlocked.collectAsState()
    val journalHomeSummary by viewModel.journalHomeSummary.collectAsState()
    val isStateLoading by viewModel.isStateLoading.collectAsState()
    val stateLoadError by viewModel.stateLoadError.collectAsState()

    var todayStr by rememberSaveable { mutableStateOf(DateTimeUtils.todayStr()) }
    var activeSectionId by rememberSaveable { mutableStateOf(VaultSection.OVERVIEW.id) }
    var inboxStatusId by rememberSaveable { mutableStateOf(CaptureStatus.INBOX.id) }
    var resourceTypeId by rememberSaveable { mutableStateOf(VaultResourceType.ALL.id) }
    var resourceQuery by rememberSaveable { mutableStateOf("") }
    var resourceTopic by rememberSaveable { mutableStateOf<String?>(null) }
    var resourceStatusId by rememberSaveable { mutableStateOf(VaultResourceStatusFilter.ALL.id) }
    var playbookCategoryId by rememberSaveable { mutableStateOf("all") }
    var expandedPlaybookId by rememberSaveable { mutableStateOf<String?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val freshToday = DateTimeUtils.todayStr()
        if (freshToday != todayStr) {
            todayStr = freshToday
        }
    }

    val activeSection = VaultSection.entries.firstOrNull { it.id == activeSectionId } ?: VaultSection.OVERVIEW
    val inboxStatus = CaptureStatus.entries.firstOrNull { it.id == inboxStatusId } ?: CaptureStatus.INBOX
    val vaultSectionRequest by viewModel.vaultSectionRequest.collectAsState()
    LaunchedEffect(vaultSectionRequest) {
        val requested = vaultSectionRequest ?: return@LaunchedEffect
        if (VaultSection.entries.any { it.id == requested }) activeSectionId = requested
        viewModel.consumeVaultSectionRequest()
    }
    val resourceType = VaultResourceType.entries.firstOrNull { it.id == resourceTypeId } ?: VaultResourceType.ALL
    val resourceStatus = VaultResourceStatusFilter.entries.firstOrNull { it.id == resourceStatusId }
        ?: VaultResourceStatusFilter.ALL

    // Extra defense-in-depth: apply FLAG_SECURE when viewing the Journal privacy section while App Lock is on
    ScreenSecurityEffect(secure = appState.pinLockEnabled && activeSection == VaultSection.JOURNAL)

    val snapshot = remember(appState, journalHomeSummary, isUnlocked, prefs.biometricUnlockEnabled, todayStr) {
        VaultWorkspaceEngine.buildSnapshot(
            state = appState,
            journalHomeSummary = journalHomeSummary,
            isUnlocked = isUnlocked,
            biometricPrefsEnabled = prefs.biometricUnlockEnabled,
            todayStr = todayStr
        )
    }

    if (isStateLoading && !snapshot.hasAnyKnowledgeContent && !snapshot.hasAnyRecordsContent && !snapshot.hasAnyStructureContent && !snapshot.hasAnyInboxContent) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            CairnStatusBanner(
                title = "Loading your vault",
                message = "Checking privacy state, notes, records, and saved resources…",
                tone = CairnBannerTone.LOADING
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!stateLoadError.isNullOrBlank()) {
            item(key = "vault_load_error") {
                CairnStatusBanner(
                    title = "Couldn't finish loading state",
                    message = stateLoadError.orEmpty(),
                    tone = CairnBannerTone.DANGER,
                    action = {
                        CairnSecondaryButton(onClick = { viewModel.retryLoadState() }) {
                            Text("Retry Load")
                        }
                    }
                )
            }
        }

        item(key = "vault_header_sections") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Notes, records & resources",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = style.text2,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = if (snapshot.privacy.pinLockEnabled) {
                            if (snapshot.privacy.isUnlocked) "Unlocked" else "Locked"
                        } else {
                            "Local-first"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = style.text3
                    )
                }
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(VaultSection.entries, key = { it.id }) { section ->
                        val label = if (section == VaultSection.INBOX && snapshot.inbox.counts.inbox > 0) {
                            "${section.label} (${snapshot.inbox.counts.inbox})"
                        } else {
                            section.label
                        }
                        CairnSelectChip(
                            label = label,
                            selected = activeSection == section,
                            onClick = { activeSectionId = section.id },
                            isEmberHighlight = activeSection == section
                        )
                    }
                }
            }
        }

        when (activeSection) {
            VaultSection.OVERVIEW -> vaultOverviewSection(
                snapshot = snapshot,
                onSelectSection = { activeSectionId = it.id },
                onOpenFieldbook = { guideId -> viewModel.openFieldbook(guideId) },
                onOpenCapture = { viewModel.setQuickAddOpen(true) },
                onLockNow = { viewModel.lockSession() },
                onNavigate = onNavigate,
                onNavigateGrowth = onNavigateGrowth
            )

            VaultSection.INBOX -> vaultInboxSection(
                snapshot = snapshot,
                selectedStatus = inboxStatus,
                onSelectStatus = { inboxStatusId = it.id },
                onOpenCapture = { viewModel.setQuickAddOpen(true) },
                onConvertToTask = { viewModel.convertCaptureToTask(it) },
                onConvertToGoal = { viewModel.convertCaptureToGoal(it) },
                onConvertToNote = { viewModel.convertCaptureToNote(it) },
                onArchive = { viewModel.archiveCapture(it) },
                onTrash = { viewModel.trashCapture(it) },
                onRestore = { viewModel.restoreCapture(it) },
                onDeletePermanently = { viewModel.deleteCapturePermanently(it) }
            )

            VaultSection.JOURNAL -> vaultJournalSection(
                snapshot = snapshot,
                onLockNow = { viewModel.lockSession() },
                onNavigate = onNavigate
            )

            VaultSection.KNOWLEDGE -> vaultKnowledgeSection(
                snapshot = snapshot,
                onOpenFieldbook = { guideId -> viewModel.openFieldbook(guideId) },
                onNavigateGrowth = onNavigateGrowth
            )

            VaultSection.PLAYBOOKS -> vaultPlaybooksSection(
                completedPlaybookIds = appState.englishPracticeStudio?.completedPlaybookIds.orEmpty(),
                selectedCategoryId = playbookCategoryId,
                onSelectCategory = { playbookCategoryId = it },
                expandedGuideId = expandedPlaybookId,
                onToggleGuideExpanded = { id -> expandedPlaybookId = id },
                onPracticePlaybook = { id, saveToRecall ->
                    viewModel.practiceEnglishPlaybook(id, saveToRecall = saveToRecall)
                }
            )

            VaultSection.RECORDS -> vaultRecordsSection(
                snapshot = snapshot,
                onNavigateGrowth = onNavigateGrowth
            )

            VaultSection.STRUCTURE -> vaultStructureSection(
                snapshot = snapshot,
                onNavigateGrowth = onNavigateGrowth
            )

            VaultSection.RESOURCES -> vaultResourcesSection(
                snapshot = snapshot,
                selectedType = resourceType,
                onSelectType = { resourceTypeId = it.id },
                resourceQuery = resourceQuery,
                onResourceQueryChange = { resourceQuery = it },
                selectedTopic = resourceTopic,
                onSelectTopic = { resourceTopic = it },
                selectedStatus = resourceStatus,
                onSelectStatus = { resourceStatusId = it.id },
                onOpenClxPackage = { pkgId -> viewModel.selectClxPackage(pkgId) },
                onNavigateGrowth = onNavigateGrowth,
                onOpenResourceCapture = { viewModel.openResourceCapture() },
                curatedLibrary = appState.curatedLibrary,
                viewModel = viewModel
            )
        }
    }
}
