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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import com.selfcarehero.nativeapp.domain.AnalyticsAndReviewEngine
import com.selfcarehero.nativeapp.domain.NativeBuildIdentity
import com.selfcarehero.nativeapp.domain.PinAttemptLimiter
import com.selfcarehero.nativeapp.domain.PinLockoutState
import com.selfcarehero.nativeapp.domain.XpAndStreakEngine
import com.selfcarehero.nativeapp.plugins.PluginSlotId
import com.selfcarehero.nativeapp.ui.*
import com.selfcarehero.nativeapp.ui.components.BoundIsolatedHostSlotSection
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnDomainTabItem
import com.selfcarehero.nativeapp.ui.components.CairnDomainTabStrip
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnMark
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnStatPill
import com.selfcarehero.nativeapp.ui.components.CairnSubTabBar
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.components.CategoryIconTile
import com.selfcarehero.nativeapp.ui.components.CategoryTileSize
import com.selfcarehero.nativeapp.ui.components.DataSafeguardsPanel
import com.selfcarehero.nativeapp.ui.components.RewardShopPanel
import com.selfcarehero.nativeapp.ui.components.ScreenSecurityEffect
import com.selfcarehero.nativeapp.ui.components.ThemePersonalizationPanel
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

private val SETTINGS_IDENTITY_ROUTES = listOf(
    "about" to "About",
    "selftest" to "Device self-test & checklist"
)

private data class LifeSystemLessonItem(
    val number: Int,
    val title: String,
    val body: String,
    val rule: String
)

private val LIFE_SYSTEM_LESSONS = listOf(
    LifeSystemLessonItem(1, "What Life Systems Are", "A Life System is a repeatable method that makes useful action easier on ordinary and imperfect days. It connects a clear purpose to concrete minimum and standard actions anchored to a real cue.", "Key distinction: A system designs the environment, trigger, and fallback—not just the wish."),
    LifeSystemLessonItem(2, "Outcome vs. System", "An outcome describes a future milestone you want to reach. A system describes what you repeatedly do when a cue arrives, independent of distant scoreboards.", "Practical rule: Goals clarify direction; systems determine what happens on a Tuesday morning."),
    LifeSystemLessonItem(3, "Minimum / Standard / Stretch Spectrum", "Separating actions into Minimum (hard days), Standard (normal capacity), and Stretch (optional bonus) prevents all-or-nothing collapse.", "Test your minimum: Could you still complete it on a headache day after poor sleep? If not, shrink it."),
    LifeSystemLessonItem(4, "Anchors, Cues & Implementation Intentions", "Relying on memory fails under stress. An implementation intention anchors a behavior to an existing daily event, physical object, and location.", "Formula: After [existing cue], I will do [specific action] in [place/context]."),
    LifeSystemLessonItem(5, "Missed-Cue Recovery Without Guilt", "Missing an anchor does not break a day or require double makeup work tomorrow. A recovery plan names a calm secondary window where the minimum can still happen cleanly.", "No punishment math: Do the smallest useful version later in the day, then return normally tomorrow."),
    LifeSystemLessonItem(6, "Low Energy Planning", "Energy fluctuates naturally with sleep, workload, and stress. Designing a dedicated low-energy minimum keeps continuity alive without draining scarce reserves.", "On low energy: Choose the minimum action by default and ignore stretch ambitions."),
    LifeSystemLessonItem(7, "Bad Mood & Low Cognitive Bandwidth", "Emotional heaviness shrinks decision capacity. High-choice systems stall when mood drops; a low-cognitive-load fallback removes decisions entirely.", "When overwhelmed: Pick a 1-step mechanical version or pause gently without moral scoring."),
    LifeSystemLessonItem(8, "Time Pressure (60-Second Rule)", "Packed schedules compress routine windows. Instead of skipping completely or silently altering critical alarms, keep a one-minute version ready.", "Keep reminder alarms untouched; adjust only today's action size or recovery timing."),
    LifeSystemLessonItem(9, "Travel, Context Shifts & Interruptions", "Home routines often depend on specific gear, privacy, or room layout. A travel fallback preserves the underlying purpose using only portable or zero-equipment steps.", "After interruptions: Acknowledge what disrupted you, then step back in with the minimum."),
    LifeSystemLessonItem(10, "Emergencies, Illness & Pain (Compassionate Pause)", "Real emergencies, acute pain, and illness outrank tracking. Rest is active care, never failure. Pausing preserves the system architecture until recovery is safe.", "Never push unsafe physical effort to protect a chart. Pause explicitly and resume gradually."),
    LifeSystemLessonItem(11, "Repeated Friction as Design Feedback", "If you miss an action three times in a row, willpower is rarely the bottleneck. Friction signals a poorly matched trigger, oversized minimum, or bad time slot.", "Adjust the design first: shrink the minimum, clarify the first 60 seconds, or move the anchor."),
    LifeSystemLessonItem(12, "Weekly Review & Alarm Safety Boundary", "A weekly review asks honest structural questions—what worked, what hurt, and what counts as enough in a hard week. Meanwhile, phone wake-up and medicine alarms remain strictly separate.", "Boundary: Learning systems or viewing notes never changes, reschedules, or replaces device alarms.")
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SanctuaryViewModel,
    isDarkMode: Boolean,
    modifier: Modifier = Modifier,
    onOpenAlarmHealth: () -> Unit = {},
    onOpenPlugins: () -> Unit = {},
    onNavigate: (SanctuaryRoute) -> Unit = {}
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
    val activeThemePack by viewModel.activeThemePack.collectAsState()
    val activeFontPack by viewModel.activeFontPack.collectAsState()
    val resolvedFontScale by viewModel.resolvedFontScale.collectAsState()
    val resolvedMotionRuntime by viewModel.resolvedMotionRuntime.collectAsState()
    val lastThemeAuditReport by viewModel.lastThemeAuditReport.collectAsState()
    val settingsSlotContributions by viewModel.settingsSlotContributions.collectAsState()
    val progression = remember(appState.ev) { XpAndStreakEngine.computeProgression(appState.ev) }

    var subTab by rememberSaveable { mutableStateOf("profile") } // profile | resilience | appearance | notifications | data | about | selftest

    // Profile drafts
    val savedName = remember(appState.userSettings, prefs.userName) {
        (appState.userSettings?.get("name") as? JsonPrimitive)?.contentOrNull ?: prefs.userName
    }
    val savedAvatar = remember(appState.userSettings, prefs.userAvatarPath) {
        (appState.userSettings?.get("avatarPath") as? JsonPrimitive)?.contentOrNull ?: prefs.userAvatarPath
    }
    val savedStatement = remember(appState.identityCompass) {
        (appState.identityCompass?.get("coreStatement") as? JsonPrimitive)?.contentOrNull ?: ""
    }
    val savedSprint = remember(appState.sprintGoal) {
        (appState.sprintGoal?.get("title") as? JsonPrimitive)?.contentOrNull ?: ""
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

    val agentVault by viewModel.agentVault.collectAsState()

    var resilienceSubTab by rememberSaveable { mutableStateOf("mvd") }

    val tabs = remember {
        listOf(
            CairnDomainTabItem("profile", "Profile", "relationships", CairnIcons.User),
            CairnDomainTabItem("resilience", "Resilience", "health", CairnIcons.Shield),
            CairnDomainTabItem("appearance", "Appearance", "learning", CairnIcons.Palette),
            CairnDomainTabItem("notifications", "Alarms", "joy", CairnIcons.Bell),
            CairnDomainTabItem("data", "Data & Privacy", "systems", CairnIcons.Database),
            CairnDomainTabItem("selftest", "Self-Test", "deep-work", CairnIcons.Wrench),
            CairnDomainTabItem("about", "About", "rest", CairnIcons.Info)
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(style.bg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(style.listSpacing)
    ) {
        // Color-Coded Single-Row Settings Tab Strip (7 unclipped Settings sections)
        item(key = "settings_tabs") {
            CairnDomainTabStrip(
                items = tabs,
                selectedValue = subTab,
                onSelect = { subTab = it }
            )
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
                                        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                                            null
                                        } else {
                                            var sample = 1
                                            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                                            while (maxDim / sample > 256) {
                                                sample *= 2
                                            }
                                            val decodeOpts = BitmapFactory.Options().apply {
                                                inSampleSize = sample
                                                inPreferredConfig = Bitmap.Config.RGB_565
                                            }
                                            BitmapFactory.decodeFile(customAvatarPath, decodeOpts)?.asImageBitmap()
                                        }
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
                                onClick = {
                                    runCatching { imagePicker.launch(arrayOf("image/*")) }
                                        .onFailure {
                                            viewModel.showToast("No image picker available on this device.")
                                        }
                                },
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
                item(key = "settings_resilience_subtabs") {
                    val selectedCount = (appState.mvdEssentialTaskIds ?: appState.lowEnergyEssentialIds).size
                    val frictionCount = appState.frictionLogs.orEmpty().size
                    CairnSubTabBar(
                        items = remember(selectedCount, frictionCount) {
                            listOf(
                                CairnDomainTabItem("mvd", "MVD Essentials", "health", CairnIcons.Shield, selectedCount),
                                CairnDomainTabItem("friction", "Friction Patterns", "systems", CairnIcons.Activity, frictionCount)
                            )
                        },
                        selectedValue = resilienceSubTab,
                        onSelect = { resilienceSubTab = it }
                    )
                }

                if (resilienceSubTab == "mvd") {
                    item(key = "settings_resilience_mvd") {
                        val mvdActive = appState.mvdModeEnabled == true || appState.lowEnergyMode
                        val selectedIds = (appState.mvdEssentialTaskIds ?: appState.lowEnergyEssentialIds).toSet()
                        val habits = appState.nodes.filter { it.p != "0" && it.isArchived != true }
                        val healthPal = style.categoryPalette("health")

                        CairnCard(borderColor = healthPal.border) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryIconTile(category = "health", size = CategoryTileSize.MD) { tint ->
                                    Icon(CairnIcons.Shield, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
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
                                    containerColor = if (mvdActive) healthPal.main else style.surfaceSunken,
                                    contentColor = if (mvdActive) style.onEmber else style.text,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(if (mvdActive) "MVD Active" else "Enable MVD", style = MaterialTheme.typography.labelSmall)
                                }
                            }

                            HorizontalDivider(color = style.line)
                            CairnSectionTitle(
                                title = "Selected Essential MVD Practices",
                                categoryKey = "health",
                                icon = CairnIcons.Shield,
                                badgeText = "${selectedIds.size}"
                            )

                            habits.take(15).forEach { h ->
                                val isChecked = h.id in selectedIds
                                Surface(
                                    shape = RoundedCornerShape(style.smallCorner),
                                    color = if (isChecked) healthPal.soft else style.surfaceSunken,
                                    border = BorderStroke(1.dp, if (isChecked) healthPal.main else style.line),
                                    tonalElevation = 0.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(style.smallCorner))
                                        .clickable {
                                            val next = if (isChecked) selectedIds - h.id else selectedIds + h.id
                                            viewModel.setMvdEssentialIds(next.toList())
                                        }
                                        .semantics {
                                            role = Role.Checkbox
                                            selected = isChecked
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "${h.e} ${h.n}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (isChecked) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (isChecked) healthPal.ink else style.text,
                                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(style.smallCorner),
                                            color = if (isChecked) healthPal.main else style.surface,
                                            border = BorderStroke(1.dp, if (isChecked) healthPal.main else style.lineStrong),
                                            modifier = Modifier.size(22.dp)
                                        ) {
                                            if (isChecked) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(CairnIcons.Check, contentDescription = "Essential active", tint = style.onEmber, modifier = Modifier.size(14.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    item(key = "settings_resilience_friction") {
                        val logs = appState.frictionLogs.orEmpty()
                        val counts = remember(logs) {
                            val map = mutableMapOf<String, Int>()
                            logs.forEach { l -> map[l.reason] = (map[l.reason] ?: 0) + 1 }
                            map
                        }
                        val patternItems = remember(counts) {
                            listOf(
                                Triple("Low Energy", counts["low_energy"] ?: 0, CairnIcons.Zap to "rest"),
                                Triple("Lack of Focus", counts["lack_of_focus"] ?: 0, CairnIcons.Target to "deep-work"),
                                Triple("Unclear Steps", counts["unclear_steps"] ?: 0, CairnIcons.Lightbulb to "learning"),
                                Triple("Need More Time", counts["need_more_time"] ?: 0, CairnIcons.Timer to "systems"),
                                Triple("Distracted", counts["environment_distraction"] ?: 0, CairnIcons.Smartphone to "joy"),
                                Triple("Overwhelmed", counts["overwhelmed"] ?: 0, CairnIcons.Waves to "relationships"),
                                Triple("Physical / Body", counts["hormonal_shift"] ?: 0, CairnIcons.Activity to "health"),
                                Triple("Emergency", counts["unexpected_emergency"] ?: 0, CairnIcons.AlertTriangle to "deep-work"),
                                Triple("Missed Cue", counts["forgot"] ?: 0, CairnIcons.Clock to "joy"),
                                Triple("Autopilot", counts["muscle_memory_autopilot"] ?: 0, CairnIcons.RefreshCw to "systems"),
                                Triple("Other", counts["other"] ?: 0, CairnIcons.Edit3 to "rest")
                            )
                        }

                        CairnCard(borderColor = style.categoryPalette("systems").border) {
                            CairnSectionTitle(
                                title = "Friction Log Patterns",
                                subtitle = "Design feedback across ${logs.size} gentle check-ins",
                                categoryKey = "systems",
                                icon = CairnIcons.Activity,
                                badgeText = "${logs.size}"
                            )
                            patternItems.chunked(2).forEach { pair ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    pair.forEach { (label, cnt, iconAndCat) ->
                                        CairnStatPill(
                                            label = label,
                                            value = "$cnt",
                                            categoryKey = iconAndCat.second,
                                            icon = iconAndCat.first,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                            if (logs.isNotEmpty()) {
                                HorizontalDivider(color = style.line)
                                CairnSectionTitle(
                                    title = "Recent Friction Logs",
                                    categoryKey = "systems",
                                    icon = CairnIcons.Activity
                                )
                                logs.take(5).forEach { log ->
                                    val noteText = log.customNote?.takeIf { it.isNotBlank() } ?: log.note?.takeIf { it.isNotBlank() }
                                    CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(log.taskTitle ?: log.taskId, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = style.text, modifier = Modifier.weight(1f).padding(end = 8.dp))
                                            CairnTagBadge(text = log.reason.replace('_', ' '), isEmber = true)
                                        }
                                        if (!noteText.isNullOrBlank()) {
                                            Text(
                                                text = "\"$noteText\"",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = style.text2
                                            )
                                        }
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
                item(key = "settings_appearance_tier4_bridge") {
                    SanctuarySectionCard(
                        title = "Appearance & Media Studio",
                        subtitle = "Theme packs, WCAG checks, typefaces & calm audio",
                        categoryKey = "learning",
                        icon = CairnIcons.Palette,
                        actionLabel = "Open Studio",
                        onAction = {
                            viewModel.openAppearanceStudio()
                            onOpenPlugins()
                        }
                    ) {
                        Text(
                            text = "Discover plugin-installed theme packs, WCAG AA contrast audits, typography scales, non-alarm meditation audio cues, and Watch dial previews.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CairnSunkenBox(modifier = Modifier.weight(1f), contentPadding = PaddingValues(10.dp)) {
                                Text("Theme Pack", style = MaterialTheme.typography.labelSmall, color = style.text2)
                                Text(
                                    text = activeThemePack.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (lastThemeAuditReport?.passedWcagAa != false) "WCAG AA Verified" else "Rollback Active",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.ok
                                )
                            }
                            CairnSunkenBox(modifier = Modifier.weight(1f), contentPadding = PaddingValues(10.dp)) {
                                Text("Font & Scale", style = MaterialTheme.typography.labelSmall, color = style.text2)
                                Text(
                                    text = activeFontPack.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = String.format(java.util.Locale.US, "%.2fx · %s", resolvedFontScale, resolvedMotionRuntime.packName),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                    color = style.emberText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        CairnPrimaryButton(
                            onClick = {
                                viewModel.openAppearanceStudio()
                                onOpenPlugins()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(CairnIcons.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open Appearance & Media Studio")
                        }
                    }
                }
            }

            // SUB-TAB 4: ALARMS & NATIVE RELIABILITY
            "notifications" -> {
                item(key = "settings_alarms_panel") {
                    SanctuarySectionCard(
                        title = "Alarm Reliability & Health Check",
                        subtitle = "${alarmHealth.passedChecksCount} of ${alarmHealth.totalChecksCount} device checks passing",
                        categoryKey = if (alarmHealth.allCriticalReady) "systems" else "deep-work",
                        icon = CairnIcons.Bell,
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

            // SUB-TAB 5: DATA & PRIVACY (PIN + Backups + AI Vault + Plugins + Rewards + Reset)
            "data" -> {
                item(key = "settings_ai_copilot_vault_card") {
                    val activeProvider = agentVault.activeProviderKind
                    val hasStoredKey = !activeProvider.requiresApiKey ||
                        !agentVault.apiKeysByProvider[activeProvider.id].isNullOrBlank()
                    SanctuarySectionCard(
                        title = "In-App AI & Agent Vault",
                        subtitle = "Context-aware co-pilot & encrypted device keystore",
                        categoryKey = "learning",
                        icon = CairnIcons.Bot,
                        actionLabel = "Open AI Co-Pilot",
                        onAction = { onNavigate(SanctuaryRoute.AI_HUB) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${activeProvider.label} · ${agentVault.selectedModelId.ifBlank { activeProvider.defaultModelId }}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text
                                )
                                Text(
                                    text = "Mode: ${agentVault.flightMode.label} · Hard wake & medicine alarms locked",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = CairnMonoFamily,
                                    color = style.text2
                                )
                            }
                            CairnTagBadge(
                                text = if (hasStoredKey) "Keystore Ready" else "Needs Key",
                                isEmber = !hasStoredKey
                            )
                        }
                        CairnPrimaryButton(
                            onClick = { onNavigate(SanctuaryRoute.AI_HUB) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(CairnIcons.Bot, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open AI Command Center (Freefall · OpenSky · Spacedive)")
                        }
                    }
                }
                item(key = "settings_data_safeguards") {
                    DataSafeguardsPanel(
                        viewModel = viewModel,
                        onOpenPlugins = onOpenPlugins
                    )
                }
                item(key = "settings_plugins_and_selftest") {
                    SanctuarySectionCard(
                        title = "Plugins, Diagnostics & Hygiene",
                        subtitle = "Visual builder, self-test & sample task cleanup",
                        categoryKey = "systems",
                        icon = CairnIcons.Wrench
                    ) {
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
                        val placeholderCount = remember(appState) { AnalyticsAndReviewEngine.countPlaceholderItems(appState) }
                        CairnSecondaryButton(
                            onClick = { viewModel.clearDemoAndPlaceholders() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(CairnIcons.Sparkles, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Clear Sample & Placeholder Tasks", modifier = Modifier.weight(1f))
                            CairnTagBadge(text = "$placeholderCount found", isEmber = placeholderCount > 0)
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
                    val debugMarker = if (BuildConfig.DEBUG) BuildConfig.DEBUG_BUILD_MARKER else ""
                    val buildInfoLine = NativeBuildIdentity.formatBuildInfoLine(
                        appName = BuildConfig.APP_DISPLAY_NAME,
                        buildKind = BuildConfig.BUILD_TYPE_LABEL,
                        versionName = BuildConfig.VERSION_NAME,
                        versionCode = BuildConfig.VERSION_CODE.toLong(),
                        buildTimeUtc = BuildConfig.BUILD_TIME_UTC,
                        sourceHash = BuildConfig.SOURCE_HASH,
                        gitSha = BuildConfig.GIT_COMMIT_SHA,
                        buildRunId = BuildConfig.BUILD_RUN_ID,
                        debugMarker = debugMarker
                    )
                    SanctuarySectionCard(
                        title = "About Cairn",
                        subtitle = "Offline build identity & local schema",
                        categoryKey = "rest",
                        icon = CairnIcons.Info
                    ) {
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
                        CairnSunkenBox {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Android Alarm Architecture", style = MaterialTheme.typography.labelSmall, color = style.text2)
                                Text("UX-01 ExactAlarm", style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily), fontWeight = FontWeight.SemiBold, color = style.text)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Time Block Storage", style = MaterialTheme.typography.labelSmall, color = style.text2)
                                Text("UX-02 Schema v${appState.v}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily), fontWeight = FontWeight.SemiBold, color = style.text)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Storage Privacy", style = MaterialTheme.typography.labelSmall, color = style.text2)
                                Text("100% On-Device", style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily), fontWeight = FontWeight.SemiBold, color = style.ok)
                            }
                        }
                        Text(
                            text = "Privacy & Architecture: Offline-first native Kotlin + Jetpack Compose app. Zero WebView, zero web asset bundle, zero trackers or ads. Network stays inactive unless you opt in to an AI provider.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                        var showLifeGuideDialog by remember { mutableStateOf(false) }
                        var showOssDialog by remember { mutableStateOf(false) }
                        CairnSecondaryButton(
                            onClick = { showLifeGuideDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(CairnIcons.BookOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open Life Systems Guide")
                        }
                        CairnSecondaryButton(
                            onClick = { showOssDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Open-Source Licenses & Attribution")
                        }
                        if (showLifeGuideDialog) {
                            Dialog(onDismissRequest = { showLifeGuideDialog = false }) {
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
                                            "Life Systems Field Guide",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = style.text,
                                            modifier = Modifier.semantics { heading() }
                                        )
                                        Text(
                                            "Practical 12-lesson reference for designing repeatable actions that survive imperfect days.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = style.text2
                                        )
                                        LIFE_SYSTEM_LESSONS.forEach { lesson ->
                                            CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                                                Text(
                                                    "Lesson ${lesson.number} · ${lesson.title}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = style.text
                                                )
                                                Text(lesson.body, style = MaterialTheme.typography.bodySmall, color = style.text2)
                                                Text(
                                                    lesson.rule,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = style.emberText
                                                )
                                            }
                                        }
                                        CairnPrimaryButton(
                                            onClick = { showLifeGuideDialog = false },
                                            modifier = Modifier.fillMaxWidth()
                                        ) { Text("Close Guide") }
                                    }
                                }
                            }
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
                                            color = style.text,
                                            modifier = Modifier.semantics { heading() }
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

        // Phase 6 Tier-3 Error-Isolated Settings Slot
        if (settingsSlotContributions.isNotEmpty()) {
            item(key = "settings_plugin_slot") {
                BoundIsolatedHostSlotSection(
                    slotId = PluginSlotId.SETTINGS_SECTION.id,
                    contributions = settingsSlotContributions,
                    viewModel = viewModel,
                    onNavigate = onNavigate
                )
            }
        }
    }

    if (showFactoryResetConfirm) {
        var resetText by remember { mutableStateOf("") }
        var pinInput by remember { mutableStateOf("") }
        var verifyingPin by remember { mutableStateOf(false) }
        val needsPin = appState.pinLockEnabled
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
                                        val pinOk = try {
                                            !needsPin || viewModel.verifyPinWithRateLimit(pinInput)
                                        } finally {
                                            verifyingPin = false
                                        }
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
