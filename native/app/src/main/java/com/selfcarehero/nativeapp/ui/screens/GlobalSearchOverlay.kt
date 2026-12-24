package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.domain.GlobalSearchActionKind
import com.selfcarehero.nativeapp.domain.GlobalSearchEngine
import com.selfcarehero.nativeapp.domain.GlobalSearchFilterCategory
import com.selfcarehero.nativeapp.domain.GlobalSearchResult
import com.selfcarehero.nativeapp.domain.GlobalSearchSuggestion
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnEmptyState
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.components.ScreenSecurityEffect
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import kotlinx.coroutines.delay

/**
 * Local-first, privacy-aware global search overlay accessible across Cairn's five primary
 * destinations (Today, Plan, Learn, Vault, You) and secondary tools.
 *
 * Security & privacy:
 * - Queries live ViewModel state without maintaining duplicate stores or caches.
 * - Protected journal entries are strictly excluded while `pinLockEnabled && lockJournal && !isUnlocked`.
 * - Masked Money amounts remain masked inside search previews.
 * - Enforces FLAG_SECURE whenever session is unlocked under App Lock.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GlobalSearchOverlay(
    viewModel: SanctuaryViewModel,
    onDismiss: () -> Unit,
    onExecuteAction: (actionKind: GlobalSearchActionKind, targetId: String?, secondaryId: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val appState by viewModel.appState.collectAsState()
    val journalRecords by viewModel.journalRecords.collectAsState()
    val isUnlocked by viewModel.isUnlocked.collectAsState()

    var rawQuery by rememberSaveable { mutableStateOf("") }
    var debouncedQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilterId by rememberSaveable { mutableStateOf(GlobalSearchFilterCategory.ALL.id) }
    var resourceFiltersExpanded by rememberSaveable { mutableStateOf(false) }
    var resourceQuickFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var isDebouncing by remember { mutableStateOf(false) }

    val selectedFilter = GlobalSearchFilterCategory.entries.firstOrNull { it.id == selectedFilterId }
        ?: GlobalSearchFilterCategory.ALL

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    // Prevent screenshots or Recents captures while unlocked under App Lock
    ScreenSecurityEffect(secure = appState.pinLockEnabled && isUnlocked)

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    LaunchedEffect(rawQuery) {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) {
            debouncedQuery = ""
            isDebouncing = false
        } else if (trimmed != debouncedQuery) {
            isDebouncing = true
            delay(150L)
            debouncedQuery = trimmed
            isDebouncing = false
        } else {
            isDebouncing = false
        }
    }

    val rawResponse = remember(appState, journalRecords, isUnlocked, debouncedQuery, selectedFilter) {
        GlobalSearchEngine.search(
            state = appState,
            query = debouncedQuery,
            selectedFilter = selectedFilter,
            journalRecords = journalRecords,
            isUnlocked = isUnlocked,
            maxResults = 80
        )
    }
    val response = remember(rawResponse, resourceQuickFilter) {
        val qf = resourceQuickFilter
        if (qf.isNullOrBlank()) {
            rawResponse
        } else {
            val filtered = rawResponse.results.filter { item ->
                when (qf) {
                    "broken" -> item.badge?.contains("broken", ignoreCase = true) == true
                    "review" -> item.badge?.contains("review", ignoreCase = true) == true
                    "reading" -> item.badge?.contains("continue", ignoreCase = true) == true
                    "pack" -> item.secondaryId == "research_pack"
                    else -> true
                }
            }
            rawResponse.copy(results = filtered, totalMatchCount = filtered.size)
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = style.bg
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 900.dp)
            ) {
                // Top Search Header Bar
                Surface(
                    color = style.surface,
                    border = BorderStroke(1.dp, style.line),
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Search Cairn",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text,
                                modifier = Modifier.semantics { heading() }
                            )
                            TextButton(
                                onClick = {
                                    keyboardController?.hide()
                                    onDismiss()
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(
                                    text = "Cancel",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = style.emberText,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = rawQuery,
                                onValueChange = { rawQuery = it },
                                singleLine = true,
                                placeholder = {
                                    Text(
                                        text = "Search tasks, goals, lessons, Vault…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = style.text3,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = CairnIcons.Search,
                                        contentDescription = null,
                                        tint = style.text2,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                trailingIcon = if (rawQuery.isNotEmpty()) {
                                    {
                                        IconButton(
                                            onClick = { rawQuery = "" },
                                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        ) {
                                            Icon(
                                                imageVector = CairnIcons.X,
                                                contentDescription = "Clear search",
                                                tint = style.text2,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                } else null,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        debouncedQuery = rawQuery.trim()
                                        isDebouncing = false
                                        keyboardController?.hide()
                                    }
                                ),
                                shape = RoundedCornerShape(style.controlCorner),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = style.sage,
                                    unfocusedBorderColor = style.line,
                                    focusedContainerColor = style.surfaceRaised,
                                    unfocusedContainerColor = style.surfaceSunken,
                                    focusedTextColor = style.text,
                                    unfocusedTextColor = style.text,
                                    cursorColor = style.emberText
                                ),
                                textStyle = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .focusRequester(focusRequester)
                            )
                        }

                        if (isDebouncing) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    color = style.ember,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Searching…",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2
                                )
                            }
                        }

                        // Category filter strip
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GlobalSearchFilterCategory.entries.forEach { cat ->
                                val count = response.countsByCategory[cat]
                                val label = if (debouncedQuery.isNotEmpty() && count != null) {
                                    "${cat.label} ($count)"
                                } else {
                                    cat.label
                                }
                                CairnSelectChip(
                                    label = label,
                                    selected = selectedFilter == cat,
                                    onClick = { selectedFilterId = cat.id },
                                    isEmberHighlight = selectedFilter == cat
                                )
                            }
                            CairnSelectChip(
                                label = if (!resourceQuickFilter.isNullOrBlank()) {
                                    "Filter: $resourceQuickFilter"
                                } else if (resourceFiltersExpanded) {
                                    "Hide Filters"
                                } else {
                                    "Filters"
                                },
                                selected = resourceFiltersExpanded || !resourceQuickFilter.isNullOrBlank(),
                                onClick = { resourceFiltersExpanded = !resourceFiltersExpanded },
                                isEmberHighlight = !resourceQuickFilter.isNullOrBlank()
                            )
                        }
                        if (resourceFiltersExpanded) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "reading" to "Reading",
                                    "review" to "Needs Review",
                                    "broken" to "Broken Link",
                                    "pack" to "Packs"
                                ).forEach { (id, label) ->
                                    CairnSelectChip(
                                        label = label,
                                        selected = resourceQuickFilter == id,
                                        onClick = {
                                            resourceQuickFilter = if (resourceQuickFilter == id) null else id
                                        }
                                    )
                                }
                                if (!resourceQuickFilter.isNullOrBlank()) {
                                    CairnSelectChip(
                                        label = "Reset",
                                        selected = false,
                                        onClick = { resourceQuickFilter = null }
                                    )
                                }
                            }
                        }
                    }
                }

                // Results & Discovery Body
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Explicit privacy indicator whenever Journal or Review lock is active
                    val showJournalPrivacyBanner = response.journalLocked &&
                        (selectedFilter == GlobalSearchFilterCategory.JOURNAL || debouncedQuery.isEmpty() || response.query.contains("journal", ignoreCase = true))
                    val showReviewsOnlyBanner = !response.journalLocked && response.reviewsLocked &&
                        (selectedFilter == GlobalSearchFilterCategory.JOURNAL || debouncedQuery.isEmpty() || response.query.contains("review", ignoreCase = true))
                    if (showJournalPrivacyBanner || showReviewsOnlyBanner) {
                        item(key = "search_journal_privacy_banner") {
                            val restPal = style.categoryPalette("rest")
                            val bannerTitle = if (showJournalPrivacyBanner) {
                                "Private Journal Protected"
                            } else {
                                "Private Reviews Protected"
                            }
                            val bannerBody = if (showJournalPrivacyBanner) {
                                response.journalAccessNote.orEmpty()
                            } else {
                                "Weekly and monthly reviews are excluded from search while App Lock is engaged. Unlock in Journal to include them."
                            }
                            CairnCard(borderColor = restPal.border) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = CairnIcons.Lock,
                                        contentDescription = null,
                                        tint = restPal.ink,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = bannerTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = style.text
                                        )
                                        Text(
                                            text = bannerBody,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = style.text2
                                        )
                                    }
                                    CairnSecondaryButton(
                                        onClick = {
                                            keyboardController?.hide()
                                            onExecuteAction(GlobalSearchActionKind.OPEN_REFLECT, null, null)
                                        }
                                    ) {
                                        Text("Unlock")
                                    }
                                }
                            }
                        }
                    }

                    if (response.isMoneyMasked && (selectedFilter == GlobalSearchFilterCategory.MONEY || response.results.any { it.category == GlobalSearchFilterCategory.MONEY })) {
                        item(key = "search_money_mask_banner") {
                            CairnSunkenBox {
                                Text(
                                    text = "Money Privacy Mask is active — financial balances and ledger notes stay hidden in search results.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2
                                )
                            }
                        }
                    }

                    if (debouncedQuery.isEmpty()) {
                        item(key = "search_empty_guidance") {
                            CairnCard(borderColor = style.line) {
                                Text(
                                    text = "Find anything across your workspace",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text,
                                    modifier = Modifier.semantics { heading() }
                                )
                                Text(
                                    text = "Search tasks, time blocks, goals, roadmap projects, habits, routines, lessons, Fieldbook playbooks, Things Learned, Life Atlas records, Mind Map concepts, saved resources, and ventures.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text2
                                )
                                CairnPrimaryButton(
                                    onClick = {
                                        keyboardController?.hide()
                                        onExecuteAction(GlobalSearchActionKind.QUICK_ADD_TASK, null, null)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = CairnIcons.Plus,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text("Quick Add Task or Block")
                                    }
                                }
                            }
                        }

                        item(key = "search_suggestions_heading") {
                            Text(
                                text = "Quick Jumps",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text,
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .semantics { heading() }
                            )
                        }

                        items(response.emptyQuerySuggestions, key = { it.id }) { suggestion ->
                            SearchSuggestionRow(
                                suggestion = suggestion,
                                onClick = {
                                    keyboardController?.hide()
                                    onExecuteAction(suggestion.actionKind, suggestion.targetId, null)
                                }
                            )
                        }
                    } else if (response.results.isEmpty()) {
                        item(key = "search_no_results") {
                            CairnEmptyState(
                                title = "No results for \"${response.query}\"",
                                message = if (selectedFilter != GlobalSearchFilterCategory.ALL) {
                                    "Try switching the filter to All, shortening your query, or creating a new task directly."
                                } else {
                                    "Try another keyword or create a new task right away."
                                },
                                icon = CairnIcons.Search,
                                categoryKey = "systems",
                                action = {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (selectedFilter != GlobalSearchFilterCategory.ALL) {
                                            CairnSecondaryButton(onClick = { selectedFilterId = GlobalSearchFilterCategory.ALL.id }) {
                                                Text("Show All Categories")
                                            }
                                        }
                                        CairnPrimaryButton(
                                            onClick = {
                                                keyboardController?.hide()
                                                onExecuteAction(GlobalSearchActionKind.QUICK_ADD_TASK, null, null)
                                            }
                                        ) {
                                            Text("Quick Add Task")
                                        }
                                    }
                                }
                            )
                        }
                    } else {
                        item(key = "search_results_summary") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .semantics { liveRegion = LiveRegionMode.Polite },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${response.totalMatchCount} result(s) sorted by relevance",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = style.text2
                                )
                                TextButton(
                                    onClick = {
                                        keyboardController?.hide()
                                        onExecuteAction(GlobalSearchActionKind.QUICK_ADD_TASK, null, null)
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        text = "+ Quick Add",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = style.emberText,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        items(response.results, key = { it.id }) { item ->
                            SearchResultRow(
                                item = item,
                                onClick = {
                                    keyboardController?.hide()
                                    onExecuteAction(item.actionKind, item.targetId, item.secondaryId)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchResultRow(
    item: GlobalSearchResult,
    onClick: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val pal = style.categoryPalette(item.categoryKey)
    val icon = iconForCategory(item.category)

    Surface(
        shape = RoundedCornerShape(style.controlCorner),
        color = style.surface,
        border = BorderStroke(1.dp, style.line),
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(RoundedCornerShape(style.controlCorner))
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(style.smallCorner),
                color = pal.soft,
                border = BorderStroke(1.dp, pal.border),
                tonalElevation = 0.dp,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = pal.ink,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CairnTagBadge(
                        text = item.typeLabel,
                        tint = pal.ink,
                        background = pal.soft,
                        border = pal.border
                    )
                    if (!item.badge.isNullOrBlank() && !item.badge.equals(item.typeLabel, ignoreCase = true)) {
                        CairnTagBadge(text = item.badge)
                    }
                }
            }
            Icon(
                imageVector = CairnIcons.ChevronRight,
                contentDescription = null,
                tint = style.text3,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun SearchSuggestionRow(
    suggestion: GlobalSearchSuggestion,
    onClick: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val pal = style.categoryPalette(suggestion.categoryKey)
    Surface(
        shape = RoundedCornerShape(style.controlCorner),
        color = style.surface,
        border = BorderStroke(1.dp, style.line),
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(style.controlCorner))
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = CairnIcons.Sparkles,
                contentDescription = null,
                tint = pal.ink,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = suggestion.label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = suggestion.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            CairnTagBadge(text = suggestion.badge, tint = pal.ink, background = pal.soft, border = pal.border)
            Icon(
                imageVector = CairnIcons.ChevronRight,
                contentDescription = null,
                tint = style.text3,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

private fun iconForCategory(category: GlobalSearchFilterCategory): ImageVector = when (category) {
    GlobalSearchFilterCategory.ALL -> CairnIcons.Search
    GlobalSearchFilterCategory.TASKS_HABITS -> CairnIcons.CheckCircle2
    GlobalSearchFilterCategory.GOALS_PROJECTS -> CairnIcons.Target
    GlobalSearchFilterCategory.LEARNING -> CairnIcons.BookOpen
    GlobalSearchFilterCategory.NOTES_VAULT -> CairnIcons.FolderOpen
    GlobalSearchFilterCategory.RESOURCES -> CairnIcons.Globe
    GlobalSearchFilterCategory.MONEY -> CairnIcons.Coins
    GlobalSearchFilterCategory.JOURNAL -> CairnIcons.FileText
}
