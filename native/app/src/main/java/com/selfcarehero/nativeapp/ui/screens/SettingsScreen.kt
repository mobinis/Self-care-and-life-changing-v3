package com.selfcarehero.nativeapp.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.BuildConfig
import com.selfcarehero.nativeapp.domain.NativeBuildIdentity
import com.selfcarehero.nativeapp.domain.PinAttemptLimiter
import com.selfcarehero.nativeapp.domain.PinLockoutState
import com.selfcarehero.nativeapp.domain.XpAndStreakEngine
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnMark
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.components.DataSafeguardsPanel
import com.selfcarehero.nativeapp.ui.components.RewardShopPanel
import com.selfcarehero.nativeapp.ui.components.ScreenSecurityEffect
import com.selfcarehero.nativeapp.ui.components.ThemePersonalizationPanel
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.CairnSectionKicker
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

private data class SettingsTabDef(
    val id: String,
    val label: String,
    val icon: ImageVector
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SanctuaryViewModel,
    isDarkMode: Boolean,
    modifier: Modifier = Modifier,
    onOpenAlarmHealth: () -> Unit = {},
    onOpenPlugins: () -> Unit = {}
) {
    val style = LocalSanctuaryStyle.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val appState by viewModel.appState.collectAsState()
    val alarmHealth by viewModel.alarmHealth.collectAsState()
    val prefs by viewModel.prefs.collectAsState()
    val selfTestState by viewModel.selfTestState.collectAsState()
    val isRunningSelfTest by viewModel.isRunningSelfTest.collectAsState()
    val guidedCountdownSec by viewModel.guidedCountdownSeconds.collectAsState()
    val guidedCountdownLabel by viewModel.guidedCountdownLabel.collectAsState()
    val selfTestInspector by viewModel.selfTestInspector.collectAsState()
    val lastProbeOutput by viewModel.lastProbeOutput.collectAsState()
    val alarmEvents by viewModel.alarmEvents.collectAsState()
    val crashReport by viewModel.crashReport.collectAsState()
    val progression = remember(appState.ev) { XpAndStreakEngine.computeProgression(appState.ev) }

    var subTab by rememberSaveable { mutableStateOf("profile") } // profile | resilience | appearance | notifications | data | about | selftest

    // Profile drafts
    val savedName = remember(appState.userSettings, prefs.userName) {
        appState.userSettings?.get("name")?.jsonPrimitive?.contentOrNull ?: prefs.userName
    }
    val savedAvatar = remember(appState.userSettings, prefs.userAvatarPath) {
        appState.userSettings?.get("avatarPath")?.jsonPrimitive?.contentOrNull ?: prefs.userAvatarPath
    }
    val savedStatement = remember(appState.identityCompass) {
        appState.identityCompass?.get("coreStatement")?.jsonPrimitive?.contentOrNull ?: ""
    }
    val savedSprint = remember(appState.sprintGoal) {
        appState.sprintGoal?.get("title")?.jsonPrimitive?.contentOrNull ?: ""
    }
    var userName by remember(savedName) { mutableStateOf(savedName) }
    var coreStatement by remember(savedStatement) { mutableStateOf(savedStatement) }
    var sprintTitle by remember(savedSprint) { mutableStateOf(savedSprint) }
    var customAvatarPath by remember(savedAvatar) { mutableStateOf(savedAvatar) }
    var showFactoryResetConfirm by remember { mutableStateOf(false) }

    ScreenSecurityEffect(secure = subTab == "data" || showFactoryResetConfirm)

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                viewModel.copyMediaToAppStorage(uri, subdir = "icons", prefix = "avatar").onSuccess { path ->
                    customAvatarPath = path
                    viewModel.saveProfile(userName, coreStatement, sprintTitle, path)
                    viewModel.showToast("Custom icon validated and saved")
                }.onFailure { err ->
                    viewModel.showToast("Icon rejected: ${err.message}")
                }
            }
        }
    }

    val tabs = remember {
        listOf(
            SettingsTabDef("profile", "Profile", CairnIcons.User),
            SettingsTabDef("resilience", "Resilience", CairnIcons.Shield),
            SettingsTabDef("appearance", "Appearance", CairnIcons.Palette),
            SettingsTabDef("notifications", "Alarms", CairnIcons.Bell),
            SettingsTabDef("data", "Data & Privacy", CairnIcons.Database),
            SettingsTabDef("about", "About", CairnIcons.Info)
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(style.bg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(style.listSpacing)
    ) {
        // Preview 2x3 6-Tab Navigation Grid
        item(key = "settings_tabs") {
            CairnSunkenBox(contentPadding = PaddingValues(6.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    tabs.chunked(3).forEach { rowTabs ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowTabs.forEach { tab ->
                                val active = subTab == tab.id || (subTab == "selftest" && tab.id == "data")
                                Surface(
                                    shape = RoundedCornerShape(style.controlCorner),
                                    color = if (active) style.primary else Color.Transparent,
                                    tonalElevation = 0.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(style.controlCorner))
                                        .clickable { subTab = tab.id }
                                        .semantics {
                                            role = Role.Tab
                                            selected = active
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            tab.icon,
                                            contentDescription = null,
                                            tint = if (active) style.onPrimary else style.text2,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (active) style.onPrimary else style.text2,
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
        }

        when (subTab) {
            // SUB-TAB 1: PROFILE
            "profile" -> {
                item(key = "settings_profile_card") {
                    var avatarBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
                    var avatarReadable by remember { mutableStateOf(true) }
                    LaunchedEffect(customAvatarPath) {
                        if (customAvatarPath.isBlank()) {
                            avatarBitmap = null
                            avatarReadable = true
                        } else {
                            val result = withContext(Dispatchers.IO) {
                                if (!viewModel.isMediaReadable(customAvatarPath)) {
                                    null to false
                                } else {
                                    val bmp = runCatching {
                                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                                        BitmapFactory.decodeFile(customAvatarPath, bounds)
                                        var sample = 1
                                        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                                        while (maxDim / sample > 256) {
                                            sample *= 2
                                        }
                                        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                                        BitmapFactory.decodeFile(customAvatarPath, decodeOpts)?.asImageBitmap()
                                    }.getOrNull()
                                    bmp to (bmp != null)
                                }
                            }
                            avatarBitmap = result.first
                            avatarReadable = result.second
                        }
                    }

                    CairnCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                modifier = Modifier.size(48.dp),
                                shape = RoundedCornerShape(style.controlCorner),
                                color = style.emberSoft,
                                border = BorderStroke(
                                    1.dp,
                                    if (customAvatarPath.isNotBlank() && !avatarReadable) style.danger else style.ember.copy(alpha = 0.35f)
                                ),
                                tonalElevation = 0.dp
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    val bmp = avatarBitmap
                                    when {
                                        bmp != null -> Image(
                                            bitmap = bmp,
                                            contentDescription = "Preview icon",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        else -> CairnMark(
                                            size = 28.dp,
                                            emberTopStone = true,
                                            isDark = isDarkMode,
                                            description = "Default icon"
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = userName.ifBlank { "Personal Profile" },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text,
                                    modifier = Modifier.semantics { heading() }
                                )
                                Text(
                                    text = "Level ${progression.level} · ${progression.rankTitle} · ${appState.coins} coins · ${appState.dailyThreeStreak.cur}d rhythm",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                    color = style.text2
                                )
                            }
                        }

                        HorizontalDivider(color = style.line)

                        OutlinedTextField(
                            value = userName,
                            onValueChange = { userName = it },
                            label = { Text("Display Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = coreStatement,
                            onValueChange = { coreStatement = it },
                            label = { Text("Personal Note & Purpose") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = sprintTitle,
                            onValueChange = { sprintTitle = it },
                            label = { Text("90-Day Sprint Focus") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            CairnSecondaryButton(
                                onClick = { imagePicker.launch(arrayOf("image/*")) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(CairnIcons.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Choose icon")
                            }
                            if (customAvatarPath.isNotBlank()) {
                                CairnSecondaryButton(
                                    onClick = {
                                        customAvatarPath = ""
                                        viewModel.saveProfile(userName, coreStatement, sprintTitle, "")
                                        viewModel.showToast("Custom icon removed")
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(CairnIcons.Trash2, contentDescription = null, modifier = Modifier.size(16.dp), tint = style.danger)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Remove", color = style.danger)
                                }
                            }
                        }
                        CairnPrimaryButton(
                            onClick = { viewModel.saveProfile(userName, coreStatement, sprintTitle, customAvatarPath) },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Save Profile") }
                    }
                }
            }

            // SUB-TAB 2: RESILIENCE (MVD Mode + Selected Essential Practices + Friction Log Patterns)
            "resilience" -> {
                item(key = "settings_resilience_mvd") {
                    val mvdActive = appState.mvdModeEnabled == true || appState.lowEnergyMode
                    val selectedIds = (appState.mvdEssentialTaskIds ?: appState.lowEnergyEssentialIds).toSet()
                    val habits = appState.nodes.filter { it.p != "0" && it.isArchived != true }

                    CairnCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    "Minimum Viable Day (MVD Mode)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text
                                )
                                Text(
                                    "Reduces Today to only your essential minimum practices on low-energy days.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text2
                                )
                            }
                            CairnPrimaryButton(
                                onClick = { viewModel.toggleMvdMode() },
                                containerColor = if (mvdActive) style.ember else style.surfaceSunken,
                                contentColor = if (mvdActive) style.onEmber else style.text,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(if (mvdActive) "MVD Active" else "Enable MVD", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        HorizontalDivider(color = style.line)
                        Text(
                            "SELECTED ESSENTIAL MVD PRACTICES (${selectedIds.size})",
                            style = CairnSectionKicker,
                            color = style.text2
                        )

                        habits.take(15).forEach { h ->
                            val isChecked = h.id in selectedIds
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        val next = if (isChecked) selectedIds - h.id else selectedIds + h.id
                                        viewModel.setMvdEssentialIds(next.toList())
                                    }
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = {
                                        val next = if (it) selectedIds + h.id else selectedIds - h.id
                                        viewModel.setMvdEssentialIds(next.toList())
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = style.primary,
                                        checkmarkColor = style.onPrimary
                                    )
                                )
                                Text("${h.e} ${h.n}", style = MaterialTheme.typography.bodySmall, color = style.text)
                            }
                        }
                    }
                }

                item(key = "settings_resilience_friction") {
                    val logs = appState.frictionLogs.orEmpty()
                    val counts = remember(logs) {
                        val map = mutableMapOf<String, Int>()
                        logs.forEach { l -> map[l.reason] = (map[l.reason] ?: 0) + 1 }
                        map
                    }
                    val patternItems = remember(counts) {
                        listOf(
                            Triple("Low Energy", counts["low_energy"] ?: 0, CairnIcons.Zap),
                            Triple("Lack of Focus", counts["lack_of_focus"] ?: 0, CairnIcons.Target),
                            Triple("Unclear Steps", counts["unclear_steps"] ?: 0, CairnIcons.Lightbulb),
                            Triple("Need More Time", counts["need_more_time"] ?: 0, CairnIcons.Timer),
                            Triple("Distracted", counts["environment_distraction"] ?: 0, CairnIcons.Smartphone),
                            Triple("Overwhelmed", counts["overwhelmed"] ?: 0, CairnIcons.Waves),
                            Triple("Physical / Body", counts["hormonal_shift"] ?: 0, CairnIcons.Activity),
                            Triple("Emergency", counts["unexpected_emergency"] ?: 0, CairnIcons.AlertTriangle),
                            Triple("Missed Cue", counts["forgot"] ?: 0, CairnIcons.Clock),
                            Triple("Autopilot", counts["muscle_memory_autopilot"] ?: 0, CairnIcons.RefreshCw),
                            Triple("Other", counts["other"] ?: 0, CairnIcons.Edit3)
                        )
                    }

                    SanctuarySectionCard(title = "FRICTION LOG PATTERNS (${logs.size} ENTRIES)") {
                        patternItems.chunked(2).forEach { pair ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEach { (label, cnt, icon) ->
                                    CairnSunkenBox(modifier = Modifier.weight(1f), contentPadding = PaddingValues(10.dp)) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(icon, contentDescription = null, tint = style.text2, modifier = Modifier.size(16.dp))
                                            Text("$cnt", style = MaterialTheme.typography.titleSmall.copy(fontFamily = CairnMonoFamily), fontWeight = FontWeight.SemiBold, color = style.text)
                                            Text(label, style = MaterialTheme.typography.labelSmall, color = style.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                        if (logs.isNotEmpty()) {
                            HorizontalDivider(color = style.line)
                            Text("RECENT FRICTION LOGS", style = CairnSectionKicker, color = style.text2)
                            logs.take(5).forEach { log ->
                                CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(log.taskTitle ?: log.taskId, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = style.text, modifier = Modifier.weight(1f))
                                        CairnTagBadge(text = log.reason.replace('_', ' '))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // SUB-TAB 3: APPEARANCE (Fonts + Theme Presets + Layout Density + Accent + Per-Screen Overrides)
            "appearance" -> {
                item(key = "settings_appearance_panel") {
                    ThemePersonalizationPanel(
                        viewModel = viewModel,
                        isDarkMode = isDarkMode
                    )
                }
            }

            // SUB-TAB 4: ALARMS & NATIVE RELIABILITY
            "notifications" -> {
                item(key = "settings_alarms_panel") {
                    SanctuarySectionCard(
                        title = "ALARM RELIABILITY & HEALTH CHECK (${alarmHealth.passedChecksCount}/${alarmHealth.totalChecksCount})",
                        actionLabel = "Open Health Check",
                        onAction = {
                            viewModel.selectRemindersSubTab("health")
                            onOpenAlarmHealth()
                        }
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (alarmHealth.allCriticalReady) {
                                    "Exact alarms, notifications, lockscreen alerts, and alarm volume look healthy. ${alarmHealth.scheduledCount} schedules armed."
                                } else {
                                    "One or more critical settings need attention so reminders and hard alarms always fire on time."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (alarmHealth.allCriticalReady) style.text2 else style.danger,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            CairnTagBadge(
                                text = if (alarmHealth.allCriticalReady) "Native Ready" else "Check Needed",
                                isEmber = !alarmHealth.allCriticalReady
                            )
                        }
                        CairnPrimaryButton(
                            onClick = {
                                viewModel.selectRemindersSubTab("health")
                                onOpenAlarmHealth()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Open Alarm Health Check & 10s Test") }
                        Text(
                            text = "${appState.advancedReminders.orEmpty().size} scheduled reminders · ${appState.multiDayAlarms.orEmpty().size} multi-day recurring alarms",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                            color = style.text2
                        )
                    }
                }
            }

            // SUB-TAB 5: DATA & PRIVACY (PIN + Backups + Plugins + Rewards + Self-Test + Reset)
            "data" -> {
                item(key = "settings_data_safeguards") {
                    DataSafeguardsPanel(
                        viewModel = viewModel,
                        onOpenPlugins = onOpenPlugins
                    )
                }
                item(key = "settings_plugins_and_selftest") {
                    SanctuarySectionCard(title = "PLUGINS, DIAGNOSTICS & HYGIENE") {
                        CairnSecondaryButton(
                            onClick = onOpenPlugins,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(CairnIcons.Puzzle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open Plugins & Visual Builder")
                        }
                        CairnSecondaryButton(
                            onClick = { subTab = "selftest" },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(CairnIcons.Wrench, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open Device Self-Test & Checklist")
                        }
                        CairnSecondaryButton(
                            onClick = { viewModel.clearDemoAndPlaceholders() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(CairnIcons.Sparkles, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Clear Sample & Placeholder Tasks")
                        }
                        CairnPrimaryButton(
                            onClick = { showFactoryResetConfirm = true },
                            containerColor = style.danger,
                            contentColor = style.onPrimary,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Factory Reset App State") }
                    }
                }
                item(key = "settings_reward_shop") {
                    RewardShopPanel(viewModel = viewModel)
                }
            }

            // SUB-TAB 6: ABOUT
            "about" -> {
                item(key = "settings_about_identity") {
                    val buildInfoLine = NativeBuildIdentity.formatBuildInfoLine(
                        appName = BuildConfig.APP_DISPLAY_NAME,
                        buildKind = BuildConfig.BUILD_TYPE_LABEL,
                        versionName = BuildConfig.VERSION_NAME,
                        versionCode = BuildConfig.VERSION_CODE.toLong(),
                        buildTimeUtc = BuildConfig.BUILD_TIME_UTC,
                        sourceHash = BuildConfig.SOURCE_HASH
                    )
                    SanctuarySectionCard(title = "ABOUT") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CairnMark(
                                size = 48.dp,
                                emberTopStone = true,
                                isDark = isDarkMode,
                                description = "Cairn"
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = BuildConfig.APP_DISPLAY_NAME,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text
                                )
                                Text(
                                    text = "Small stones, steady days.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text2
                                )
                                Text(
                                    text = "Version ${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE}) · Schema v${appState.v}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = CairnMonoFamily,
                                    color = style.emberText
                                )
                            }
                        }
                        Text(
                            text = "Cairn is an offline-first personal tool for repeatable Life Systems, time blocking, and recovery on difficult days without shame metrics.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                        CairnSunkenBox {
                            Text(
                                text = buildInfoLine,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = CairnMonoFamily,
                                fontWeight = FontWeight.Medium,
                                color = style.text
                            )
                        }
                        CairnSecondaryButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(buildInfoLine))
                                viewModel.showToast("Build identity line copied")
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(CairnIcons.Copy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy Build Info Line")
                        }
                        CairnPrimaryButton(
                            onClick = { subTab = "selftest" },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Open Device self-test & checklist")
                        }
                        HorizontalDivider(color = style.line)
                        Text(
                            text = "Privacy & Architecture: 100% offline-first native Kotlin + Jetpack Compose app. Zero WebView, zero web asset bundle, zero network trackers or ads.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                        var showOssDialog by remember { mutableStateOf(false) }
                        CairnSecondaryButton(
                            onClick = { showOssDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Open-Source Licenses & Attribution")
                        }
                        if (showOssDialog) {
                            Dialog(onDismissRequest = { showOssDialog = false }) {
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
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            "Open-Source Licenses & Notices",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = style.text
                                        )
                                        Text(
                                            "Cairn uses open-source libraries under Apache License 2.0:",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = style.text2
                                        )
                                        listOf(
                                            "• Kotlin Standard Library & Kotlinx Serialization (Apache-2.0)",
                                            "• AndroidX Jetpack Compose UI, Material3 & Navigation (Apache-2.0)",
                                            "• AndroidX Room, DataStore, WorkManager, Biometric & SplashScreen (Apache-2.0)",
                                            "• AOSP DeskClock alarm reliability reference patterns (Apache-2.0; full attribution in THIRD_PARTY_NOTICES.md)"
                                        ).forEach { line ->
                                            Text(line, style = MaterialTheme.typography.bodySmall, color = style.text)
                                        }
                                        CairnPrimaryButton(
                                            onClick = { showOssDialog = false },
                                            modifier = Modifier.fillMaxWidth()
                                        ) { Text("Close") }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // DEVICE SELF-TEST & CHECKLIST VIEW
            "selftest" -> selfTestAndChecklistItems(
                viewModel = viewModel,
                state = selfTestState,
                isRunning = isRunningSelfTest,
                countdownSeconds = guidedCountdownSec,
                countdownLabel = guidedCountdownLabel,
                inspector = selfTestInspector,
                lastProbeOutput = lastProbeOutput,
                recentEvents = alarmEvents,
                crashReport = crashReport,
                onDismissCrashReport = { viewModel.dismissCrashReport() }
            )
        }
    }

    if (showFactoryResetConfirm) {
        var resetText by remember { mutableStateOf("") }
        var pinInput by remember { mutableStateOf("") }
        var verifyingPin by remember { mutableStateOf(false) }
        val needsPin = appState.pinLockEnabled && appState.pinHash.isNotBlank()
        val lockoutState = PinLockoutState(
            failedAttempts = prefs.pinFailedAttempts,
            lockedUntilEpochMs = prefs.pinLockedUntilEpochMs
        )
        var remainingCooldownSec by remember(lockoutState.lockedUntilEpochMs) {
            mutableIntStateOf(PinAttemptLimiter.remainingCooldownSeconds(lockoutState))
        }
        LaunchedEffect(lockoutState.lockedUntilEpochMs) {
            while (true) {
                val rem = PinAttemptLimiter.remainingCooldownSeconds(lockoutState)
                remainingCooldownSec = rem
                if (rem <= 0) break
                delay(500L)
            }
        }
        Dialog(onDismissRequest = { if (!verifyingPin) showFactoryResetConfirm = false }) {
            ScreenSecurityEffect(secure = true)
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surfaceRaised,
                border = BorderStroke(1.dp, style.danger.copy(alpha = 0.6f)),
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
                        "Confirm Factory Reset",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = style.danger
                    )
                    Text(
                        "Type RESET below to wipe all local data back to the v24 starter state.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    OutlinedTextField(value = resetText, onValueChange = { resetText = it }, label = { Text("Type RESET") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (needsPin) {
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { pinInput = it.filter(Char::isDigit).take(4) },
                            enabled = remainingCooldownSec <= 0 && !verifyingPin,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            label = {
                                Text(
                                    when {
                                        remainingCooldownSec > 0 -> "Locked for ${remainingCooldownSec}s"
                                        verifyingPin -> "Verifying PIN..."
                                        else -> "Verify 4-Digit PIN"
                                    }
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(
                            onClick = { showFactoryResetConfirm = false },
                            enabled = !verifyingPin,
                            modifier = Modifier.weight(1f)
                        ) { Text("Cancel") }
                        CairnPrimaryButton(
                            onClick = {
                                if (resetText.trim() != "RESET") {
                                    viewModel.showToast("Type RESET to confirm")
                                } else if (needsPin && remainingCooldownSec > 0) {
                                    viewModel.showToast("PIN entry locked for ${remainingCooldownSec}s")
                                } else {
                                    scope.launch {
                                        verifyingPin = true
                                        val pinOk = !needsPin || viewModel.verifyPinWithRateLimit(pinInput)
                                        verifyingPin = false
                                        if (pinOk) {
                                            viewModel.performFactoryReset()
                                            showFactoryResetConfirm = false
                                        } else {
                                            viewModel.showToast("Invalid PIN")
                                        }
                                    }
                                }
                            },
                            enabled = (!needsPin || remainingCooldownSec <= 0) && !verifyingPin,
                            containerColor = style.danger,
                            contentColor = style.onPrimary,
                            modifier = Modifier.weight(1f)
                        ) { Text(if (verifyingPin) "Checking..." else "Reset") }
                    }
                }
            }
        }
    }
}
