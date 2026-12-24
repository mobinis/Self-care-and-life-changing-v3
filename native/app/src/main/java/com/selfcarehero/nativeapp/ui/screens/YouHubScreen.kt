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
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.YouSection
import com.selfcarehero.nativeapp.domain.YouWorkspaceEngine
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.CairnBannerTone
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnStatusBanner
import com.selfcarehero.nativeapp.ui.openLearningEcosystem
import com.selfcarehero.nativeapp.ui.openMoneyPillar
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle

/**
 * Reconstructed You workspace organizing personal identity/preferences, development,
 * separated Money & Venture Pillar entry points, body/personal practices, and clearly
 * separated Application Settings — without duplicating data owners or inferring traits.
 */
@Composable
fun YouHubScreen(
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
    var activeSectionId by rememberSaveable { mutableStateOf(YouSection.OVERVIEW.id) }
    var templateFeedback by rememberSaveable { mutableStateOf<String?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val freshToday = DateTimeUtils.todayStr()
        if (freshToday != todayStr) {
            todayStr = freshToday
        }
    }

    val activeSection = YouSection.entries.firstOrNull { it.id == activeSectionId } ?: YouSection.OVERVIEW

    val snapshot = remember(
        appState,
        prefs,
        isUnlocked,
        todayStr
    ) {
        YouWorkspaceEngine.buildSnapshot(
            state = appState,
            userName = prefs.userName,
            stylePreset = prefs.stylePreset,
            isDarkModePref = prefs.isDarkMode,
            lowEnergyPref = prefs.lowEnergyMode,
            mvdPref = prefs.mvdModeEnabled,
            quietHoursStart = prefs.quietHoursStart,
            quietHoursEnd = prefs.quietHoursEnd,
            allowHardAlarms = prefs.allowHardAlarms,
            biometricPrefsEnabled = prefs.biometricUnlockEnabled,
            isUnlocked = isUnlocked,
            todayStr = todayStr
        )
    }

    if (isStateLoading && appState.nodes.isEmpty() && appState.connectedGoals.isNullOrEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            CairnStatusBanner(
                title = "Loading your profile",
                message = "Reading preferences, domains, body practices, and money summaries…",
                tone = CairnBannerTone.LOADING
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!stateLoadError.isNullOrBlank()) {
            item(key = "you_load_error") {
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

        item(key = "you_header_sections") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Profile, domains & money",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = style.text2,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = snapshot.profile.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = style.text3
                    )
                }
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(YouSection.entries, key = { it.id }) { section ->
                        CairnSelectChip(
                            label = section.label,
                            selected = activeSection == section,
                            onClick = { activeSectionId = section.id },
                            isEmberHighlight = activeSection == section
                        )
                    }
                }
            }
        }

        when (activeSection) {
            YouSection.OVERVIEW -> youOverviewSection(
                snapshot = snapshot,
                journalSummary = journalHomeSummary,
                isJournalLocked = appState.pinLockEnabled && appState.lockJournal && !isUnlocked,
                isReviewsLocked = appState.pinLockEnabled && (appState.lockReviews == true) && !isUnlocked,
                onLockNow = { viewModel.lockSession() },
                onSelectSection = { activeSectionId = it.id },
                onOpenMoneyTab = { tab -> viewModel.openMoneyPillar(tab = tab) },
                onOpenPersonalDev = { viewModel.openLearningEcosystem(mode = "domains") },
                onNavigate = onNavigate,
                onNavigateGrowth = onNavigateGrowth
            )

            YouSection.PROFILE -> youProfileSection(
                snapshot = snapshot,
                journalSummary = journalHomeSummary,
                isJournalLocked = appState.pinLockEnabled && appState.lockJournal && !isUnlocked,
                isReviewsLocked = appState.pinLockEnabled && (appState.lockReviews == true) && !isUnlocked,
                onLockNow = { viewModel.lockSession() },
                templateFeedback = templateFeedback,
                onAddFaithTemplate = {
                    var added = 0
                    viewModel.updateState(rescheduleAlarms = true) { s ->
                        val (next, count) = YouWorkspaceEngine.applyOptionalFaithTemplate(s)
                        added = count
                        next
                    }
                    templateFeedback = if (added > 0) {
                        "Added Faith & Prayer template ($added item(s)). Existing items were preserved."
                    } else {
                        "Faith & Prayer template is already present — no duplicates added."
                    }
                },
                onAddMedTemplate = {
                    var added = 0
                    viewModel.updateState(rescheduleAlarms = true) { s ->
                        val (next, count) = YouWorkspaceEngine.applyOptionalMedicationTemplate(s)
                        added = count
                        next
                    }
                    templateFeedback = if (added > 0) {
                        "Added Medication Reminder template ($added item(s)). Existing items were preserved."
                    } else {
                        "Medication Reminder template is already present — no duplicates added."
                    }
                },
                onOpenPersonalDev = { viewModel.openLearningEcosystem(mode = "domains") },
                onNavigate = onNavigate,
                onNavigateGrowth = onNavigateGrowth
            )

            YouSection.DEVELOPMENT -> youDevelopmentSection(
                snapshot = snapshot,
                onOpenPersonalDev = { viewModel.openLearningEcosystem(mode = "domains") },
                onOpenMoneyTab = { tab -> viewModel.openMoneyPillar(tab = tab) },
                onNavigate = onNavigate,
                onNavigateGrowth = onNavigateGrowth
            )

            YouSection.MONEY -> youMoneySection(
                snapshot = snapshot,
                onOpenMoneyTab = { tab -> viewModel.openMoneyPillar(tab = tab) }
            )

            YouSection.BODY -> youBodySection(
                snapshot = snapshot,
                onNavigateGrowth = onNavigateGrowth
            )

            YouSection.SETTINGS -> youSettingsSection(
                snapshot = snapshot,
                onLockNow = { viewModel.lockSession() },
                onNavigate = onNavigate
            )
        }
    }
}
