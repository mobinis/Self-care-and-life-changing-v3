package com.selfcarehero.nativeapp.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.AdaptiveReminderEngine
import com.selfcarehero.nativeapp.domain.AdvanceReminderOffset
import com.selfcarehero.nativeapp.domain.AlertItem
import com.selfcarehero.nativeapp.domain.BuiltInSoundPreset
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.FutureChecklistItem
import com.selfcarehero.nativeapp.domain.FutureHorizonPlan
import com.selfcarehero.nativeapp.domain.MultiDayAlarm
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.openFieldbook
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnDomainTabItem
import com.selfcarehero.nativeapp.ui.components.CairnDomainTabStrip
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnStatPill
import com.selfcarehero.nativeapp.ui.components.CairnSubTabBar
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnSwitch
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.components.CategoryIconTile
import com.selfcarehero.nativeapp.ui.components.CategoryTileSize
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import kotlinx.coroutines.launch
import androidx.compose.foundation.selection.toggleable

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemindersScreen(
    viewModel: SanctuaryViewModel,
    onOpenBecomingStudio: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val scope = rememberCoroutineScope()
    val appState by viewModel.appState.collectAsState()
    val alarmHealth by viewModel.alarmHealth.collectAsState()
    val subTab by viewModel.selectedRemindersSubTab.collectAsState()
    val activeReminders by viewModel.activeReminders.collectAsState()
    val alarmsInRoom by viewModel.alarms.collectAsState()
    val frictionLogs by viewModel.frictionLogs.collectAsState()
    val alarmEvents by viewModel.alarmEvents.collectAsState()

    val settings = appState.adaptiveReminderSettings ?: AdaptiveReminderEngine.DEFAULT_SETTINGS
    var showCreateAlarm by remember { mutableStateOf(false) }
    var editingAlarm by remember { mutableStateOf<MultiDayAlarm?>(null) }
    var showCreateQuickAlert by remember { mutableStateOf(false) }
    var showCreateHorizon by remember { mutableStateOf(false) }

    // Global delivery form drafts
    var allowHard by remember(settings) { mutableStateOf(settings.allowHardAlarms ?: true) }
    var defaultMode by remember(settings) { mutableStateOf(settings.defaultDeliveryMode ?: "normal") }
    var quietStart by remember(settings) { mutableStateOf(settings.quietHoursStart) }
    var quietEnd by remember(settings) { mutableStateOf(settings.quietHoursEnd) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(style.bg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(style.listSpacing)
    ) {
        // 1. Adaptive Reminders Header Card + Color-Coded Tab Switcher
        item {
            val joyPal = style.categoryPalette("joy")
            CairnCard(borderColor = joyPal.border) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryIconTile(category = "joy", size = CategoryTileSize.MD) { tint ->
                        Icon(CairnIcons.Bell, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "Adaptive Reminders",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = style.displayFontFamily),
                                fontWeight = FontWeight.SemiBold,
                                color = style.text,
                                modifier = Modifier.semantics { heading() }
                            )
                            CairnTagBadge(
                                text = "${activeReminders.size}",
                                tint = joyPal.ink,
                                background = joyPal.soft,
                                border = joyPal.border
                            )
                        }
                        Text(
                            "Unified cross-domain intelligence & mindful cues",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                        Text(
                            "${alarmsInRoom.count { it.enabled }} active schedules · ${activeReminders.size} cues",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = CairnMonoFamily,
                            color = style.text3
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(style.controlCorner),
                            color = style.surfaceSunken,
                            border = BorderStroke(1.dp, style.line),
                            tonalElevation = 0.dp
                        ) {
                            IconButton(
                                onClick = { viewModel.toggleAdaptiveSoundEnabled() },
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(
                                    if (settings.soundEnabled) CairnIcons.Volume2 else CairnIcons.VolumeX,
                                    contentDescription = if (settings.soundEnabled) "Mute reminder audio" else "Unmute reminder audio",
                                    tint = if (settings.soundEnabled) style.ok else style.text2,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        val healthPal = style.categoryPalette("health")
                        Surface(
                            shape = RoundedCornerShape(style.controlCorner),
                            color = if (subTab == "health") healthPal.soft else style.surfaceSunken,
                            border = BorderStroke(1.dp, if (subTab == "health") healthPal.main else style.line),
                            tonalElevation = 0.dp
                        ) {
                            IconButton(
                                onClick = { viewModel.selectRemindersSubTab(if (subTab == "health") "feed" else "health") },
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(
                                    CairnIcons.SlidersHorizontal,
                                    contentDescription = "Reminder Delivery Settings",
                                    tint = if (subTab == "health") healthPal.main else style.text2,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                val reminderTabs = remember(
                    alarmHealth.passedChecksCount,
                    alarmHealth.totalChecksCount,
                    appState.multiDayAlarms,
                    appState.rm.size,
                    activeReminders.size,
                    appState.futureHorizonPlans
                ) {
                    listOf(
                        CairnDomainTabItem("feed", "Adaptive", "joy", CairnIcons.Sparkles, activeReminders.size),
                        CairnDomainTabItem("multiday", "Alarms", "deep-work", CairnIcons.Bell, appState.multiDayAlarms.orEmpty().size + appState.rm.size),
                        CairnDomainTabItem("health", "Health Check", "health", CairnIcons.Shield),
                        CairnDomainTabItem("horizon", "Future Plans", "systems", CairnIcons.Calendar, appState.futureHorizonPlans.orEmpty().size)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val activeAlertCount = alarmsInRoom.count { it.enabled } + appState.rm.count { it.active != false }
                    CairnStatPill(
                        label = "Active Alerts",
                        value = "$activeAlertCount",
                        categoryKey = "deep-work",
                        icon = CairnIcons.Bell,
                        modifier = Modifier.weight(1f)
                    )
                    CairnStatPill(
                        label = "Health Checks",
                        value = "${alarmHealth.passedChecksCount}/${alarmHealth.totalChecksCount}",
                        categoryKey = "health",
                        icon = CairnIcons.ShieldCheck,
                        modifier = Modifier.weight(1f)
                    )
                    CairnStatPill(
                        label = "Quiet Window",
                        value = "${settings.quietHoursStart}–${settings.quietHoursEnd}",
                        categoryKey = "rest",
                        icon = CairnIcons.Moon,
                        modifier = Modifier.weight(1f)
                    )
                }

                CairnDomainTabStrip(
                    items = reminderTabs,
                    selectedValue = subTab,
                    onSelect = { viewModel.selectRemindersSubTab(it) }
                )
            }
        }

        when (subTab) {
            "health" -> {
                item {
                    AlarmHealthCheckSection(
                        health = alarmHealth,
                        scheduler = viewModel.scheduler,
                        alarmEvents = alarmEvents,
                        onBuildDiagnosticLog = { viewModel.buildAlarmDiagnosticLogText() },
                        onRefresh = { viewModel.refreshAlarmHealth() },
                        onTriggerQuickTest = { delaySeconds, hardMode ->
                            viewModel.triggerQuickAlarmTest(delaySeconds, hardMode)
                        },
                        onToast = { viewModel.showToast(it) }
                    )
                }

                item {
                    SanctuarySectionCard(
                        title = "Global Delivery & Quiet Hours",
                        subtitle = "Choose calm notifications or full-screen wake alarms",
                        categoryKey = "systems",
                        icon = CairnIcons.Shield
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    "Allow Hard Lockscreen Alarms",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text
                                )
                                Text(
                                    "Uses Full-Screen Intent (zero overlay permission needed)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2
                                )
                            }
                            CairnSwitch(
                                checked = allowHard,
                                onCheckedChange = { allowHard = it },
                                contentDescriptionLabel = "Allow Hard Lockscreen Alarms"
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("normal" to "Default: Normal Alert", "hard" to "Default: Hard Lockscreen").forEach { (m, label) ->
                                CairnSelectChip(
                                    label = label,
                                    selected = defaultMode == m,
                                    onClick = { defaultMode = m },
                                    isEmberHighlight = true,
                                    modifier = Modifier.semantics {
                                        role = Role.Tab
                                        selected = defaultMode == m
                                    }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            QuietHourDropdownField(
                                label = "Quiet Start",
                                value = quietStart,
                                options = QUIET_START_OPTIONS,
                                onSelect = { quietStart = it },
                                modifier = Modifier.weight(1f)
                            )
                            QuietHourDropdownField(
                                label = "Quiet End",
                                value = quietEnd,
                                options = QUIET_END_OPTIONS,
                                onSelect = { quietEnd = it },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        CairnPrimaryButton(
                            onClick = { viewModel.updateAdaptiveSettings(allowHard, defaultMode, quietStart, quietEnd) },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Save Global Alarm Settings") }
                    }
                }
            }

            "multiday" -> {
                item {
                    var alarmSubFilter by rememberSaveable { mutableStateOf("all") } // all | recurring | quick
                    val multiList = appState.multiDayAlarms.orEmpty()
                    SanctuarySectionCard(
                        title = "Alarms & Quick Alerts",
                        subtitle = "Multi-day schedules and quick chime/lockscreen cues",
                        categoryKey = "deep-work",
                        icon = CairnIcons.Bell,
                        actionLabel = "+ New Alarm",
                        onAction = { editingAlarm = null; showCreateAlarm = true }
                    ) {
                        CairnSubTabBar(
                            items = listOf(
                                CairnDomainTabItem("all", "All", "deep-work", badgeCount = multiList.size + appState.rm.size),
                                CairnDomainTabItem("recurring", "Recurring", "systems", badgeCount = multiList.size),
                                CairnDomainTabItem("quick", "Quick Alerts", "joy", badgeCount = appState.rm.size)
                            ),
                            selectedValue = alarmSubFilter,
                            onSelect = { alarmSubFilter = it }
                        )
                        if (alarmSubFilter == "all" || alarmSubFilter == "recurring") {
                        if (multiList.isEmpty()) {
                            Text(
                                "No custom Multi-Day alarms yet. Create weekday, interval, or multi-time schedules with custom audio.",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2
                            )
                        }
                        multiList.forEach { al ->
                            val entityKey = "mda:${al.id}"
                            val roomEnabled = alarmsInRoom.firstOrNull { it.id == entityKey }?.enabled ?: al.enabled
                            CairnSunkenBox(
                                borderColor = if (al.deliveryMode == "hard") style.categoryPalette("relationships").border else style.line
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(style.smallCorner))
                                            .clickable { editingAlarm = al; showCreateAlarm = true }
                                            .padding(end = 8.dp, top = 6.dp, bottom = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
                                    ) {
                                        val presetLabel = BuiltInSoundPreset.fromKey(al.soundPreset).label
                                        val customAudioPresent = !al.customAudioUrl.isNullOrBlank()
                                        val customAudioOk = !customAudioPresent || viewModel.isMediaReadable(al.customAudioUrl)
                                        val soundSummary = when {
                                            customAudioPresent && customAudioOk -> "Custom sound"
                                            customAudioPresent -> "Custom sound missing ($presetLabel fallback)"
                                            else -> presetLabel
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = al.label,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = style.text
                                            )
                                            CairnTagBadge(
                                                text = (al.deliveryMode ?: "normal").uppercase(),
                                                isEmber = al.deliveryMode == "hard"
                                            )
                                        }
                                        Text(
                                            text = "${al.times.joinToString(", ")} • every ${al.intervalDays}d • $soundSummary",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = CairnMonoFamily,
                                            color = if (customAudioPresent && !customAudioOk) style.danger else style.text2
                                        )
                                    }
                                    CairnSwitch(
                                        checked = roomEnabled,
                                        onCheckedChange = { enabled ->
                                            viewModel.toggleAlarmByEntityId(entityKey, enabled)
                                        },
                                        contentDescriptionLabel = "Toggle ${al.label}"
                                    )
                                    IconButton(
                                        onClick = { viewModel.deleteAlarmByEntityId(entityKey) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            CairnIcons.Trash2,
                                            contentDescription = "Delete",
                                            tint = style.danger,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        }
                        if (alarmSubFilter == "all" || alarmSubFilter == "quick") {
                        HorizontalDivider(color = style.line)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Quick / Med / Prayer Alerts (${appState.rm.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            CairnSecondaryButton(
                                onClick = { showCreateQuickAlert = true },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("+ Quick Alert", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        appState.rm.forEach { rm ->
                            val isActive = rm.active != false
                            val isHardAlert = rm.deliveryMode == "hard" || rm.deliveryMode == "intrusive"
                            CairnSunkenBox(
                                borderColor = if (isHardAlert) style.categoryPalette("relationships").border else style.line
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = CairnIcons.forEmojiOrKey(rm.icon ?: "bell"),
                                                contentDescription = null,
                                                tint = if (isActive) style.emberText else style.text3,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                rm.n,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isActive) style.text else style.text2
                                            )
                                        }
                                        val isBecomingCue = rm.id.startsWith("rm_bec_")
                                        val sourceTag = when {
                                            isBecomingCue -> "Becoming · Gentle · "
                                            rm.id.startsWith("rm_rg_") -> "Roadmap · "
                                            rm.id.startsWith("rm_tgt_") -> "Target · "
                                            rm.id.startsWith("rm_sched_") -> "Scheduled · "
                                            else -> ""
                                        }
                                        Text(
                                            "$sourceTag${rm.tm} • ${if (isActive) "Active" else "Paused"} • ${if (isHardAlert) "Full-Screen Alarm" else "Notification"}${rm.pillsCount?.let { " • $it left" } ?: ""}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = CairnMonoFamily,
                                            color = style.text2
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(if (isActive) "Active" else "Paused", style = MaterialTheme.typography.labelSmall, color = style.text3)
                                        CairnSwitch(
                                            checked = isActive,
                                            onCheckedChange = { checked ->
                                                viewModel.toggleQuickAlertActive(rm.id, checked)
                                            },
                                            contentDescriptionLabel = "Enable alert ${rm.n}"
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.deleteAlarmByEntityId("rm:${rm.id}") },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            CairnIcons.Trash2,
                                            contentDescription = "Delete Alert",
                                            tint = style.danger,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (rm.id.startsWith("rm_bec_")) {
                                        Text(
                                            text = "Gentle Becoming cue (never escalates to hard alarm)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = style.text2,
                                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                                        )
                                        CairnSelectChip(
                                            label = "Open Studio",
                                            selected = false,
                                            onClick = { onOpenBecomingStudio(rm.id.removePrefix("rm_bec_")) }
                                        )
                                    } else {
                                        Text(
                                            text = "Delivery: ${if (isHardAlert) "Full-Screen Hard Alarm" else "Standard Notification"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = style.text2
                                        )
                                        CairnSelectChip(
                                            label = if (isHardAlert) "Hard Alarm On" else "Standard",
                                            selected = isHardAlert,
                                            onClick = { viewModel.toggleQuickAlertDeliveryMode(rm.id, !isHardAlert) },
                                            isEmberHighlight = true
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }

            "feed" -> {
                item {
                    SanctuarySectionCard(
                        title = "Adaptive Smart Reminders",
                        subtitle = "On-device cues tuned to your routines and quiet hours",
                        categoryKey = "joy",
                        icon = CairnIcons.Sparkles
                    ) {
                        if (activeReminders.isEmpty()) {
                            Text(
                                "All adaptive reminders cleared or inside Quiet Hours.",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2
                            )
                        }
                        activeReminders.forEach { rem ->
                            CairnSunkenBox {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = CairnIcons.forEmojiOrKey(rem.icon),
                                            contentDescription = null,
                                            tint = style.emberText,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            rem.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = style.text
                                        )
                                    }
                                    Text(
                                        rem.dueTimeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = CairnMonoFamily,
                                        color = style.emberText
                                    )
                                }
                                Text(rem.message, style = MaterialTheme.typography.bodySmall, color = style.text2)
                                if (rem.actionType == "open_fieldbook" && !rem.actionPayload.isNullOrBlank()) {
                                    CairnSecondaryButton(
                                        onClick = { viewModel.openFieldbook(rem.actionPayload) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(CairnIcons.BookOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Open Guide")
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    CairnSecondaryButton(
                                        onClick = { viewModel.snoozeAdaptiveReminder(rem.id, 30) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Snooze 30m", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    CairnPrimaryButton(
                                        onClick = { viewModel.dismissAdaptiveReminderToday(rem.id) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Dismiss Today", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    SanctuarySectionCard(
                        title = "Quiet Hours & Channels",
                        subtitle = "Silence non-essential nudges while you rest",
                        categoryKey = "rest",
                        icon = CairnIcons.Moon
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            QuietHourDropdownField(
                                label = "Quiet Start",
                                value = quietStart,
                                options = QUIET_START_OPTIONS,
                                onSelect = { quietStart = it },
                                modifier = Modifier.weight(1f)
                            )
                            QuietHourDropdownField(
                                label = "Quiet End",
                                value = quietEnd,
                                options = QUIET_END_OPTIONS,
                                onSelect = { quietEnd = it },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (quietStart != settings.quietHoursStart || quietEnd != settings.quietHoursEnd) {
                            CairnPrimaryButton(
                                onClick = { viewModel.updateAdaptiveSettings(allowHard, defaultMode, quietStart, quietEnd) },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Save Quiet Hours") }
                        }
                        CairnSectionTitle(
                            title = "Enabled Reminder Channels",
                            categoryKey = "systems",
                            icon = CairnIcons.SlidersHorizontal
                        )
                        val ch = settings.channels
                        val channelRows = listOf(
                            Triple("systems", CairnIcons.Sun to "Routines & Habit Anchors", ch.routines to { v: Boolean -> ch.copy(routines = v) }),
                            Triple("deep-work", CairnIcons.Target to "Targets & Milestone Deadlines", ch.targets to { v: Boolean -> ch.copy(targets = v) }),
                            Triple("relationships", CairnIcons.HeartHandshake to "Relationship Circle Cadences", ch.relationships to { v: Boolean -> ch.copy(relationships = v) }),
                            Triple("rest", CairnIcons.Moon to "Digital Wind-Down Curfew", ch.screenCurfew to { v: Boolean -> ch.copy(screenCurfew = v) }),
                            Triple("health", CairnIcons.Clock to "Caffeine Cutoff Reminder", ch.caffeineCutoff to { v: Boolean -> ch.copy(caffeineCutoff = v) }),
                            Triple("learning", CairnIcons.BookOpen to "Roadmap Learning Sessions", ch.learning to { v: Boolean -> ch.copy(learning = v) })
                        )
                        channelRows.forEach { (catKey, meta, statePair) ->
                            val (chIcon, title) = meta
                            val (enabled, copyFn) = statePair
                            val chPal = style.categoryPalette(catKey)
                            CairnSunkenBox(
                                borderColor = if (enabled) chPal.border else style.line,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .toggleable(
                                        value = enabled,
                                        role = Role.Checkbox,
                                        onValueChange = { checked -> viewModel.updateAdaptiveChannels(copyFn(checked)) }
                                    )
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CategoryIconTile(category = catKey, size = CategoryTileSize.SM) { tint ->
                                            Icon(chIcon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
                                        }
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            color = style.text
                                        )
                                    }
                                    Checkbox(
                                        checked = enabled,
                                        onCheckedChange = null,
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = chPal.main,
                                            checkmarkColor = style.onEmber,
                                            uncheckedColor = style.text2
                                        )
                                    )
                                }
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(CairnIcons.ShieldCheck, contentDescription = null, tint = style.text3, modifier = Modifier.size(14.dp))
                            Text(
                                "100% Offline & Private on-device evaluation",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text3
                            )
                        }
                    }
                }
                if (frictionLogs.isNotEmpty() || appState.frictionLogs.orEmpty().isNotEmpty()) {
                    item {
                        SanctuarySectionCard(
                            title = "Recent Friction Logs",
                            subtitle = "Gentle notes on what got in the way",
                            categoryKey = "relationships",
                            icon = CairnIcons.Activity
                        ) {
                            appState.frictionLogs.orEmpty().take(10).forEach { f ->
                                Text(
                                    "• ${f.taskTitle ?: f.taskId}: ${f.reason}${f.note?.let { " — $it" } ?: ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text2
                                )
                            }
                        }
                    }
                }
            }

            "horizon" -> {
                item {
                    SanctuarySectionCard(
                        title = "Future Horizon Plans",
                        subtitle = "Long-range milestones with staged advance offsets",
                        categoryKey = "systems",
                        icon = CairnIcons.Calendar,
                        actionLabel = "+ Horizon Plan",
                        onAction = { showCreateHorizon = true }
                    ) {
                        val plans = appState.futureHorizonPlans.orEmpty()
                        if (plans.isEmpty()) {
                            Text(
                                "Plan future events, exams, trips, or milestones with multi-tier advance alarms (months, weeks, days, hours).",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2
                            )
                        }
                        plans.forEach { plan ->
                            CairnSunkenBox {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(CairnIcons.Calendar, contentDescription = null, tint = style.emberText, modifier = Modifier.size(16.dp))
                                            Text(
                                                plan.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = style.text
                                            )
                                        }
                                        Text(
                                            "${plan.startDate} ${plan.startTime ?: ""} • ${plan.advanceReminders.size} advance offsets",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = CairnMonoFamily,
                                            color = style.text2
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.deleteFutureHorizonPlan(plan.id) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            CairnIcons.Trash2,
                                            contentDescription = "Delete Plan",
                                            tint = style.danger,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                plan.checklistItems.forEach { chk ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .toggleable(
                                                value = chk.completed,
                                                role = Role.Checkbox,
                                                onValueChange = { viewModel.toggleFutureChecklistItem(plan.id, chk.id) }
                                            )
                                    ) {
                                        Checkbox(
                                            checked = chk.completed,
                                            onCheckedChange = null,
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = style.primary,
                                                checkmarkColor = style.onPrimary
                                            )
                                        )
                                        Text(chk.text, style = MaterialTheme.typography.bodySmall, color = style.text)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateAlarm) {
        MultiDayAlarmDialog(
            initial = editingAlarm,
            isMediaReadable = { path -> viewModel.isMediaReadable(path) },
            onPreviewSound = { presetKey, customPath -> viewModel.previewAlarmSound(presetKey, customPath) },
            onStopPreview = { viewModel.stopAlarmSoundPreview() },
            onDismiss = {
                viewModel.stopAlarmSoundPreview()
                showCreateAlarm = false
            },
            onPickRingtone = { uri, onPicked ->
                scope.launch {
                    viewModel.copyMediaToAppStorage(uri, subdir = "ringtones", prefix = "alarm").onSuccess { path ->
                        onPicked(path)
                        viewModel.showToast("Custom alarm sound validated and saved")
                    }.onFailure { err ->
                        viewModel.showToast("Audio rejected: ${err.message}")
                    }
                }
            },
            onSave = { alarm ->
                viewModel.stopAlarmSoundPreview()
                viewModel.upsertMultiDayAlarm(alarm)
                showCreateAlarm = false
            },
            onToast = { message -> viewModel.showToast(message) }
        )
    }

    if (showCreateQuickAlert) {
        var name by rememberSaveable { mutableStateOf("") }
        var nameError by remember { mutableStateOf<String?>(null) }
        var time by rememberSaveable { mutableStateOf("08:00") }
        var type by rememberSaveable { mutableStateOf("medicine") }
        var pillsStr by rememberSaveable { mutableStateOf("30") }
        var treatAsHardAlarm by rememberSaveable { mutableStateOf(false) }
        Dialog(onDismissRequest = { showCreateQuickAlert = false }) {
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
                        "New Quick / Medicine Alert",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            Triple("medicine", "Medicine", CairnIcons.Heart),
                            Triple("prayer", "Prayer", CairnIcons.Moon),
                            Triple("custom", "Custom", CairnIcons.Bell)
                        ).forEach { (id, lbl, chipIcon) ->
                            CairnSelectChip(
                                label = lbl,
                                selected = type == id,
                                onClick = { type = id },
                                icon = chipIcon,
                                isEmberHighlight = true
                            )
                        }
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            if (nameError != null && it.isNotBlank()) nameError = null
                        },
                        label = { Text("Alert Label") },
                        isError = nameError != null,
                        supportingText = nameError?.let { err -> { Text(err, color = style.danger) } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("Time HH:mm") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (type == "medicine") {
                        OutlinedTextField(value = pillsStr, onValueChange = { pillsStr = it.filter(Char::isDigit) }, label = { Text("Starting Pill Count") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                "Treat this reminder as an alarm",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            Text(
                                "Wakes lockscreen, loops sound, and bypasses DND",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                        }
                        CairnSwitch(
                            checked = treatAsHardAlarm,
                            onCheckedChange = { treatAsHardAlarm = it },
                            contentDescriptionLabel = "Treat this reminder as an alarm"
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(onClick = { showCreateQuickAlert = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        CairnPrimaryButton(
                            onClick = {
                                if (name.isBlank()) {
                                    nameError = "Enter an alert label."
                                } else {
                                    viewModel.addQuickAlert(
                                        AlertItem(
                                            id = DateTimeUtils.nextUniqueId("alt"),
                                            n = name.trim(),
                                            icon = if (type == "medicine") "💊" else if (type == "prayer") "🕌" else "🔔",
                                            type = type,
                                            active = true,
                                            tm = time.ifBlank { "08:00" },
                                            pillsCount = if (type == "medicine") pillsStr.toIntOrNull() ?: 30 else null,
                                            pillsLowThreshold = if (type == "medicine") 5 else null,
                                            deliveryMode = if (treatAsHardAlarm) "hard" else "normal"
                                        )
                                    )
                                    showCreateQuickAlert = false
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Save") }
                    }
                }
            }
        }
    }

    if (showCreateHorizon) {
        var title by rememberSaveable { mutableStateOf("") }
        var titleError by remember { mutableStateOf<String?>(null) }
        var startDate by rememberSaveable { mutableStateOf(DateTimeUtils.addDays(DateTimeUtils.todayStr(), 7)) }
        var startTime by rememberSaveable { mutableStateOf("09:00") }
        var offsetDays by rememberSaveable { mutableStateOf("1") }
        var hard by rememberSaveable { mutableStateOf(false) }
        var checkText by rememberSaveable { mutableStateOf("") }
        Dialog(onDismissRequest = { showCreateHorizon = false }) {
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
                        "New Future Horizon Plan",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            if (titleError != null && it.isNotBlank()) titleError = null
                        },
                        label = { Text("Event / Milestone Title") },
                        isError = titleError != null,
                        supportingText = titleError?.let { err -> { Text(err, color = style.danger) } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = startDate, onValueChange = { startDate = it }, label = { Text("Date YYYY-MM-DD") }, singleLine = true, modifier = Modifier.weight(1.1f))
                        OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { Text("Time HH:mm") }, singleLine = true, modifier = Modifier.weight(0.9f))
                    }
                    OutlinedTextField(value = offsetDays, onValueChange = { offsetDays = it.filter(Char::isDigit) }, label = { Text("Remind Days Before") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = checkText, onValueChange = { checkText = it }, label = { Text("Prep Checklist Item (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Hard Lockscreen Advance Alarm",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text
                        )
                        CairnSwitch(
                            checked = hard,
                            onCheckedChange = { hard = it },
                            contentDescriptionLabel = "Hard Lockscreen Advance Alarm"
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(onClick = { showCreateHorizon = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        CairnPrimaryButton(
                            onClick = {
                                if (title.isBlank()) {
                                    titleError = "Enter an event title."
                                } else {
                                    val now = System.currentTimeMillis()
                                    viewModel.addFutureHorizonPlan(
                                        FutureHorizonPlan(
                                            id = DateTimeUtils.nextUniqueId("fhp", now),
                                            title = title.trim(),
                                            startDate = startDate.ifBlank { DateTimeUtils.todayStr() },
                                            startTime = startTime.ifBlank { "09:00" },
                                            advanceReminders = listOf(
                                                AdvanceReminderOffset(
                                                    id = DateTimeUtils.nextUniqueId("adv", now),
                                                    offsetUnit = "days",
                                                    offsetValue = (offsetDays.toIntOrNull() ?: 1).coerceAtLeast(1),
                                                    enabled = true,
                                                    intensity = if (hard) "hard" else "normal"
                                                )
                                            ),
                                            checklistItems = if (checkText.isNotBlank()) {
                                                listOf(FutureChecklistItem("fchk_$now", checkText.trim(), false))
                                            } else emptyList(),
                                            createdAt = now,
                                            updatedAt = now
                                        )
                                    )
                                    showCreateHorizon = false
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Save Plan") }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MultiDayAlarmDialog(
    initial: MultiDayAlarm?,
    isMediaReadable: (String?) -> Boolean,
    onPreviewSound: (String, String?) -> Unit,
    onStopPreview: () -> Unit,
    onDismiss: () -> Unit,
    onPickRingtone: (android.net.Uri, (String) -> Unit) -> Unit,
    onSave: (MultiDayAlarm) -> Unit,
    onToast: (String) -> Unit = {}
) {
    val style = LocalSanctuaryStyle.current
    var label by rememberSaveable(initial?.id) { mutableStateOf(initial?.label ?: "") }
    var labelError by remember { mutableStateOf<String?>(null) }
    var message by rememberSaveable(initial?.id) { mutableStateOf(initial?.customMessage ?: "") }
    var timesText by rememberSaveable(initial?.id) { mutableStateOf(initial?.times?.joinToString(", ") ?: "08:00") }
    var intervalStr by rememberSaveable(initial?.id) { mutableStateOf((initial?.intervalDays ?: 1).toString()) }
    var deliveryMode by rememberSaveable(initial?.id) { mutableStateOf(initial?.deliveryMode ?: "hard") }
    var vibration by rememberSaveable(initial?.id) { mutableStateOf(initial?.vibrationPattern ?: "pulse") }
    var soundPreset by rememberSaveable(initial?.id) { mutableStateOf(BuiltInSoundPreset.fromKey(initial?.soundPreset).key) }
    var customAudioUrl by rememberSaveable(initial?.id) { mutableStateOf(initial?.customAudioUrl ?: "") }
    var isPreviewing by remember { mutableStateOf(false) }
    var selectedDays by remember { mutableStateOf(initial?.daysOfWeek?.toSet() ?: setOf(0, 1, 2, 3, 4, 5, 6)) }

    DisposableEffect(Unit) {
        onDispose { onStopPreview() }
    }

    val audioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onPickRingtone(uri) { copiedPath ->
                customAudioUrl = copiedPath
                if (isPreviewing) {
                    isPreviewing = false
                    onStopPreview()
                }
            }
        }
    }

    val hasCustomAudio = customAudioUrl.isNotBlank()
    val customAudioReadable = remember(customAudioUrl) {
        !hasCustomAudio || isMediaReadable(customAudioUrl)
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    if (initial == null) "New Multi-Day Alarm" else "Edit Alarm",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                OutlinedTextField(
                    value = label,
                    onValueChange = {
                        label = it
                        if (labelError != null && it.isNotBlank()) labelError = null
                    },
                    label = { Text("Alarm Title") },
                    isError = labelError != null,
                    supportingText = labelError?.let { err -> { Text(err, color = style.danger) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = timesText, onValueChange = { timesText = it }, label = { Text("Times HH:mm (comma-separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = intervalStr, onValueChange = { intervalStr = it.filter(Char::isDigit) }, label = { Text("Repeat Interval (days)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Text(
                    text = "Weekdays",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(0 to "Sun", 1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat").forEach { (idx, name) ->
                        CairnSelectChip(
                            label = name,
                            selected = idx in selectedDays,
                            onClick = { selectedDays = if (idx in selectedDays) selectedDays - idx else selectedDays + idx },
                            categoryKey = "deep-work"
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CairnSelectChip(label = "Normal", selected = deliveryMode == "normal", onClick = { deliveryMode = "normal" }, categoryKey = "systems")
                    CairnSelectChip(label = "Hard Lockscreen", selected = deliveryMode == "hard", onClick = { deliveryMode = "hard" }, categoryKey = "relationships")
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("none", "subtle", "pulse", "sos", "continuous").forEach { vib ->
                        CairnSelectChip(label = "Vib: $vib", selected = vibration == vib, onClick = { vibration = vib }, categoryKey = "joy")
                    }
                }

                Text(
                    text = "Select Sound",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BuiltInSoundPreset.entries.forEach { preset ->
                        CairnSelectChip(
                            label = preset.label,
                            selected = soundPreset == preset.key,
                            onClick = {
                                soundPreset = preset.key
                                if (isPreviewing) {
                                    isPreviewing = false
                                    onStopPreview()
                                }
                            },
                            isEmberHighlight = true
                        )
                    }
                }

                if (hasCustomAudio && !customAudioReadable) {
                    CairnSunkenBox(borderColor = style.danger.copy(alpha = 0.6f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(CairnIcons.AlertTriangle, contentDescription = null, tint = style.danger, modifier = Modifier.size(18.dp))
                            Text(
                                "Custom sound file is missing or unreadable. Fallback (${BuiltInSoundPreset.fromKey(soundPreset).label}) will play until replaced or removed.",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.danger
                            )
                        }
                    }
                }

                CairnSecondaryButton(
                    onClick = {
                        runCatching { audioLauncher.launch(arrayOf("audio/*")) }
                            .onFailure { onToast("No audio file picker available on this device.") }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(CairnIcons.Bell, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (!hasCustomAudio) "Choose audio file" else "Replace custom audio file")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(
                        onClick = {
                            if (isPreviewing) {
                                isPreviewing = false
                                onStopPreview()
                            } else {
                                isPreviewing = true
                                val effectiveCustom = customAudioUrl.takeIf { it.isNotBlank() && customAudioReadable }
                                onPreviewSound(soundPreset, effectiveCustom)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(if (isPreviewing) CairnIcons.Square else CairnIcons.Play, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (isPreviewing) "Stop preview" else "Preview sound",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (hasCustomAudio) {
                        CairnSecondaryButton(
                            onClick = {
                                customAudioUrl = ""
                                if (isPreviewing) {
                                    isPreviewing = false
                                    onStopPreview()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(CairnIcons.Trash2, contentDescription = null, modifier = Modifier.size(15.dp), tint = style.danger)
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "Remove sound",
                                style = MaterialTheme.typography.labelMedium,
                                color = style.danger,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Reminder Message (optional)") }, modifier = Modifier.fillMaxWidth())

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    CairnPrimaryButton(
                        onClick = {
                            if (label.isBlank()) {
                                labelError = "Enter an alarm title."
                            } else {
                                val parsedTimes = timesText.split(",").map { it.trim() }.filter { it.matches(Regex("\\d{2}:\\d{2}")) }
                                    .ifEmpty { listOf("08:00") }
                                onSave(
                                    (initial ?: MultiDayAlarm(
                                        id = DateTimeUtils.nextUniqueId("mda"),
                                        startDate = DateTimeUtils.todayStr()
                                    )).copy(
                                        label = label.trim(),
                                        times = parsedTimes,
                                        intervalDays = (intervalStr.toIntOrNull() ?: 1).coerceAtLeast(1),
                                        daysOfWeek = selectedDays.sorted(),
                                        deliveryMode = deliveryMode,
                                        vibrationPattern = vibration,
                                        soundPreset = soundPreset,
                                        customAudioUrl = customAudioUrl.takeIf { it.isNotBlank() },
                                        customMessage = message.trim().takeIf { it.isNotBlank() },
                                        enabled = true
                                    )
                                )
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Save Alarm") }
                }
            }
        }
    }
}

private val QUIET_START_OPTIONS = listOf(
    "20:00", "20:30", "21:00", "21:30", "22:00", "22:30",
    "23:00", "23:30", "00:00", "00:30", "01:00", "01:30", "02:00"
)

private val QUIET_END_OPTIONS = listOf(
    "05:00", "05:30", "06:00", "06:30", "07:00", "07:30",
    "08:00", "08:30", "09:00", "09:30", "10:00", "10:30"
)

@Composable
private fun QuietHourDropdownField(
    label: String,
    value: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    var expanded by remember { mutableStateOf(false) }
    val resolvedOptions = remember(options, value) {
        if (value.isNotBlank() && value !in options) listOf(value) + options else options
    }

    Box(modifier = modifier) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(style.controlCorner))
                .clickable(role = Role.Button) { expanded = true },
            shape = RoundedCornerShape(style.controlCorner),
            color = style.surfaceSunken,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                    Text(
                        text = value.ifBlank { "22:30" },
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = CairnMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                }
                Icon(
                    imageVector = CairnIcons.ChevronDown,
                    contentDescription = "Select $label",
                    tint = style.text2,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(style.surfaceRaised)
        ) {
            resolvedOptions.forEach { slot ->
                val isSelected = slot == value
                DropdownMenuItem(
                    text = {
                        Text(
                            text = slot,
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = CairnMonoFamily,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) style.emberText else style.text
                        )
                    },
                    onClick = {
                        onSelect(slot)
                        expanded = false
                    }
                )
            }
        }
    }
}

