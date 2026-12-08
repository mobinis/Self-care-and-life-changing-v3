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
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.BuildConfig
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.NativeBuildIdentity
import com.selfcarehero.nativeapp.domain.PinAttemptLimiter
import com.selfcarehero.nativeapp.domain.PinLockoutState
import com.selfcarehero.nativeapp.domain.ThemePersonalizationSettings
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.BiometricAuthHelper
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnMark
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSlider
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnSwitch
import com.selfcarehero.nativeapp.ui.components.ScreenSecurityEffect
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.CairnSectionKicker
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.theme.normalizeStylePresetId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.roundToInt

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
    val preview by viewModel.pendingImportPreview.collectAsState()
    val preImportRestorePointMs by viewModel.preImportRestorePointMs.collectAsState()
    val syncToken by viewModel.encryptedSyncToken.collectAsState()
    val selfTestState by viewModel.selfTestState.collectAsState()
    val isRunningSelfTest by viewModel.isRunningSelfTest.collectAsState()
    val guidedCountdownSec by viewModel.guidedCountdownSeconds.collectAsState()
    val guidedCountdownLabel by viewModel.guidedCountdownLabel.collectAsState()
    val selfTestInspector by viewModel.selfTestInspector.collectAsState()
    val lastProbeOutput by viewModel.lastProbeOutput.collectAsState()
    val alarmEvents by viewModel.alarmEvents.collectAsState()
    val crashReport by viewModel.crashReport.collectAsState()

    var subTab by rememberSaveable { mutableStateOf("profile") } // profile | selftest | about | themes | security | rewards | backup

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

    // Theme drafts
    val theme = appState.themePersonalization ?: ThemePersonalizationSettings()
    var preset by remember(theme) { mutableStateOf(normalizeStylePresetId(theme.activePreset ?: theme.preset ?: prefs.stylePreset)) }
    var density by remember(theme) { mutableStateOf(theme.layoutDensity ?: theme.density ?: "comfortable") }
    var accentHex by remember(theme) {
        val raw = theme.customAccentColor ?: theme.accentColor ?: "#E4572E"
        val upgraded = if (raw.equals("#87A96B", true) || raw.equals("#3D7D62", true)) "#E4572E" else raw
        mutableStateOf(upgraded)
    }
    var radiusFactor by remember(theme) { mutableFloatStateOf((theme.borderRadiusFactor ?: 1.0).toFloat()) }
    var reducedMotion by remember(theme) { mutableStateOf(theme.reducedMotion == true) }
    var haptics by remember(theme) { mutableStateOf(theme.enableHaptics ?: true) }
    var soundMuted by remember(theme) { mutableStateOf(theme.soundTunePreference == "muted") }

    // PIN & Biometric drafts
    var newPin by remember { mutableStateOf("") }
    var lockApp by remember(appState.lockAppLaunch) { mutableStateOf(appState.lockAppLaunch) }
    var lockJournal by remember(appState.lockJournal) { mutableStateOf(appState.lockJournal) }
    var lockUrges by remember(appState.lockUrges) { mutableStateOf(appState.lockUrges) }
    var lockReviews by remember(appState.lockReviews) { mutableStateOf(appState.lockReviews ?: true) }
    val biometricHardwareAvailable = remember(context) { BiometricAuthHelper.canAuthenticate(context) }
    var biometricEnabled by remember(appState.biometricUnlockEnabled, prefs.biometricUnlockEnabled) {
        mutableStateOf(appState.biometricUnlockEnabled == true || prefs.biometricUnlockEnabled)
    }

    // Encrypted backup drafts
    var encPassphrase by remember { mutableStateOf("") }
    var pasteToken by remember { mutableStateOf("") }
    var showFactoryResetConfirm by remember { mutableStateOf(false) }

    ScreenSecurityEffect(secure = subTab == "security" || showFactoryResetConfirm)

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

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportSafBackupToUri(uri)
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.previewSafImportFromUri(uri)
    }

    val exportEncryptedArchiveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) viewModel.exportEncryptedArchiveToUri(uri, encPassphrase)
    }

    val importEncryptedArchiveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.previewEncryptedArchiveFromUri(uri, encPassphrase)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(style.bg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(style.listSpacing)
    ) {
        item {
            CairnCard {
                Text(
                    "Settings, Themes & Vault",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "profile" to "Profile & MVD",
                        "selftest" to "Device self-test & checklist",
                        "about" to "About",
                        "themes" to "Themes & Feel",
                        "security" to "PIN Security",
                        "rewards" to "Reward Shop",
                        "backup" to "Backup & Reset"
                    ).forEach { (id, label) ->
                        CairnSelectChip(
                            label = label,
                            selected = subTab == id,
                            onClick = { subTab = id },
                            isEmberHighlight = true
                        )
                    }
                }
            }
        }

        when (subTab) {
            "profile" -> {
                item {
                    SanctuarySectionCard(
                        title = "ALARM RELIABILITY & HEALTH CHECK (${alarmHealth.passedChecksCount}/${alarmHealth.totalChecksCount})",
                        actionLabel = "Open Health Check",
                        onAction = {
                            viewModel.selectRemindersSubTab("health")
                            onOpenAlarmHealth()
                        }
                    ) {
                        Text(
                            text = if (alarmHealth.allCriticalReady) {
                                "Exact alarms, notifications, lockscreen alerts, and alarm volume look healthy. ${alarmHealth.scheduledCount} schedules armed."
                            } else {
                                "One or more critical settings need attention so reminders and hard alarms always fire on time."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (alarmHealth.allCriticalReady) style.text2 else style.danger
                        )
                        CairnPrimaryButton(
                            onClick = {
                                viewModel.selectRemindersSubTab("health")
                                onOpenAlarmHealth()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Open Alarm Health Check & 10s Test")
                        }
                        CairnSecondaryButton(
                            onClick = { subTab = "selftest" },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Open Device Self-Test & Checklist")
                        }
                        CairnSecondaryButton(
                            onClick = onOpenPlugins,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(CairnIcons.Puzzle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open Plugins & Visual Builder")
                        }
                    }
                }
                item {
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

                    SanctuarySectionCard(title = "PROFILE & IDENTITY COMPASS") {
                        OutlinedTextField(value = userName, onValueChange = { userName = it }, label = { Text("Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = coreStatement, onValueChange = { coreStatement = it }, label = { Text("Identity Statement") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = sprintTitle, onValueChange = { sprintTitle = it }, label = { Text("90-Day Sprint Focus") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                        Text("CUSTOM ICON", style = CairnSectionKicker, color = style.text2)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                modifier = Modifier.size(48.dp),
                                shape = RoundedCornerShape(style.controlCorner),
                                color = style.surfaceSunken,
                                border = BorderStroke(
                                    1.dp,
                                    if (customAvatarPath.isNotBlank() && !avatarReadable) style.danger
                                    else style.lineStrong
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
                                        customAvatarPath.isNotBlank() && !avatarReadable -> Icon(
                                            CairnIcons.AlertTriangle,
                                            contentDescription = "Missing custom icon",
                                            tint = style.danger,
                                            modifier = Modifier.size(20.dp)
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
                                    text = when {
                                        customAvatarPath.isBlank() -> "Default icon"
                                        avatarReadable -> "Preview icon active"
                                        else -> "Custom icon missing or unreadable"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (customAvatarPath.isNotBlank() && !avatarReadable) style.danger else style.text
                                )
                                Text(
                                    text = if (customAvatarPath.isNotBlank() && !avatarReadable) {
                                        "Default icon fallback is active until you choose a new image or remove it."
                                    } else {
                                        "PNG, JPG, or WebP up to 5 MiB stored privately on device."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            CairnSecondaryButton(
                                onClick = { imagePicker.launch(arrayOf("image/*")) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(CairnIcons.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Choose image")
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
                                    Text("Remove custom icon", color = style.danger)
                                }
                            }
                        }
                        CairnPrimaryButton(
                            onClick = { viewModel.saveProfile(userName, coreStatement, sprintTitle, customAvatarPath) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Save Profile")
                        }
                    }
                }
                item {
                    SanctuarySectionCard(title = "MVD ESSENTIALS SELECTOR") {
                        val selectedIds = (appState.mvdEssentialTaskIds ?: appState.lowEnergyEssentialIds).toSet()
                        val habits = appState.nodes.filter { it.p != "0" && it.isArchived != true }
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
            }

            "themes" -> item {
                SanctuarySectionCard(title = "STYLE PRESETS & TACTILE FEEL") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Dark Mode",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        CairnSwitch(
                            checked = isDarkMode,
                            onCheckedChange = { viewModel.toggleDarkMode() },
                            contentDescriptionLabel = "Dark Mode"
                        )
                    }
                    Text("3 INK & EMBER PRESETS", style = CairnSectionKicker, color = style.text2)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "ink_ember_default" to "Ink & Ember Default",
                            "editorial_paper" to "Editorial Paper",
                            "compact_grid" to "Compact Grid"
                        ).forEach { (id, label) ->
                            CairnSelectChip(
                                label = label,
                                selected = preset == id,
                                onClick = { preset = id },
                                isEmberHighlight = true
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("comfortable" to "Comfortable Density", "compact" to "Compact Density").forEach { (id, label) ->
                            CairnSelectChip(
                                label = label,
                                selected = density == id,
                                onClick = { density = id },
                                isEmberHighlight = true
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "#E4572E" to "Ember",
                            "#151515" to "Ink",
                            "#2F7A4D" to "Forest",
                            "#3B82F6" to "Cobalt",
                            "#B56E18" to "Amber"
                        ).forEach { (hex, lbl) ->
                            CairnSelectChip(
                                label = lbl,
                                selected = accentHex.equals(hex, true),
                                onClick = { accentHex = hex },
                                isEmberHighlight = true
                            )
                        }
                    }
                    OutlinedTextField(value = accentHex, onValueChange = { accentHex = it }, label = { Text("Custom Accent Hex") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text(
                        "Corner Radius Scale: ${(radiusFactor * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = CairnMonoFamily,
                        color = style.text2
                    )
                    CairnSlider(value = radiusFactor, onValueChange = { radiusFactor = it }, valueRange = 0.5f..1.4f)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Tactile Haptics", style = MaterialTheme.typography.bodySmall, color = style.text)
                        CairnSwitch(checked = haptics, onCheckedChange = { haptics = it }, contentDescriptionLabel = "Tactile Haptics")
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Reduced Motion", style = MaterialTheme.typography.bodySmall, color = style.text)
                        CairnSwitch(checked = reducedMotion, onCheckedChange = { reducedMotion = it }, contentDescriptionLabel = "Reduced Motion")
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Mute Chime Sounds", style = MaterialTheme.typography.bodySmall, color = style.text)
                        CairnSwitch(checked = soundMuted, onCheckedChange = { soundMuted = it }, contentDescriptionLabel = "Mute Chime Sounds")
                    }
                    CairnPrimaryButton(
                        onClick = {
                            viewModel.updateThemePersonalization(
                                ThemePersonalizationSettings(
                                    activePreset = preset,
                                    preset = preset,
                                    layoutDensity = density,
                                    density = density,
                                    accentColor = accentHex,
                                    customAccentColor = accentHex,
                                    borderRadiusFactor = radiusFactor.toDouble(),
                                    reducedMotion = reducedMotion,
                                    enableHaptics = haptics,
                                    soundTunePreference = if (soundMuted) "muted" else "chime"
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Apply Theme") }
                }
            }

            "security" -> item {
                SanctuarySectionCard(title = "PBKDF2 PIN & BIOMETRIC VAULT LOCK") {
                    Text(
                        if (appState.pinLockEnabled) {
                            "PIN Lock is ACTIVE (salted PBKDF2-HMAC-SHA256) with attempt rate-limiting and screenshot protection."
                        } else {
                            "Enter any 4-digit PIN to protect private vaults with PBKDF2-HMAC-SHA256."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { newPin = it.filter(Char::isDigit).take(4) },
                        label = { Text("4-Digit PIN (leave blank + Save to disable)") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Lock App Launch", style = MaterialTheme.typography.bodySmall, color = style.text)
                        CairnSwitch(checked = lockApp, onCheckedChange = { lockApp = it }, contentDescriptionLabel = "Lock App Launch")
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Lock Journal & Reflections", style = MaterialTheme.typography.bodySmall, color = style.text)
                        CairnSwitch(checked = lockJournal, onCheckedChange = { lockJournal = it }, contentDescriptionLabel = "Lock Journal & Reflections")
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Lock Urge Surfing Recovery", style = MaterialTheme.typography.bodySmall, color = style.text)
                        CairnSwitch(checked = lockUrges, onCheckedChange = { lockUrges = it }, contentDescriptionLabel = "Lock Urge Surfing Recovery")
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Lock Weekly/Monthly Reviews", style = MaterialTheme.typography.bodySmall, color = style.text)
                        CairnSwitch(checked = lockReviews, onCheckedChange = { lockReviews = it }, contentDescriptionLabel = "Lock Weekly/Monthly Reviews")
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Unlock with Biometrics (Fingerprint / Face)", style = MaterialTheme.typography.bodySmall, color = style.text)
                            if (!biometricHardwareAvailable) {
                                Text(
                                    "Set up fingerprint or face unlock in phone settings to enable biometrics.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2
                                )
                            }
                        }
                        if (biometricHardwareAvailable) {
                            CairnSwitch(
                                checked = biometricEnabled,
                                onCheckedChange = { biometricEnabled = it },
                                contentDescriptionLabel = "Unlock with Biometrics"
                            )
                        } else {
                            Text("Unavailable", style = MaterialTheme.typography.labelSmall, color = style.text3)
                        }
                    }
                    CairnPrimaryButton(
                        onClick = {
                            viewModel.savePinConfiguration(
                                rawPin = newPin,
                                lockAppLaunch = lockApp,
                                lockJournal = lockJournal,
                                lockUrges = lockUrges,
                                lockReviews = lockReviews,
                                biometricEnabled = biometricEnabled && biometricHardwareAvailable
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(CairnIcons.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (newPin.length == 4) "Save 4-Digit PIN Lock" else "Disable PIN Lock")
                    }
                }
            }

            "rewards" -> item {
                SanctuarySectionCard(title = "CARROT COIN REWARD SHOP") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            "Balance: ${appState.coins} 🪙",
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = CairnMonoFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        Text(
                            "Rest Shields: ${appState.restDayTokens} 🛡️",
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = CairnMonoFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = style.emberText
                        )
                    }
                    CairnPrimaryButton(onClick = { viewModel.buyRestDayShield(15) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Buy Rest-Day Shield Token (15 🪙)")
                    }
                    appState.rewardShop.forEach { rw ->
                        CairnSunkenBox {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        "${rw.icon} ${rw.title}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text
                                    )
                                    Text(
                                        "Redeemed ${rw.redeemedCount ?: 0} times",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = CairnMonoFamily,
                                        color = style.text2
                                    )
                                }
                                CairnSecondaryButton(onClick = { viewModel.redeemReward(rw.id) }) {
                                    Text("${rw.cost} 🪙", fontFamily = CairnMonoFamily)
                                }
                            }
                        }
                    }
                }
            }

            "backup" -> {
                item {
                    SanctuarySectionCard(title = "PORTABLE JSON BACKUP & RESTORE (v20–v24)") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            CairnPrimaryButton(
                                onClick = { exportJsonLauncher.launch("cairn-backup-${DateTimeUtils.todayStr()}.json") },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(CairnIcons.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Export JSON")
                            }
                            CairnSecondaryButton(
                                onClick = { importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(CairnIcons.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Import JSON")
                            }
                        }

                        if (preview != null) {
                            val p = preview!!
                            CairnSunkenBox(borderColor = if (p.valid) style.lineStrong else style.danger) {
                                if (!p.valid) {
                                    Text("Invalid backup: ${p.error}", color = style.danger, style = MaterialTheme.typography.bodySmall)
                                } else {
                                    Text("Verified: ${p.sourceFormat}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                                    p.inventoryDiff.forEach { d ->
                                        Text("${d.label}: ${d.current} -> ${d.incoming}", style = MaterialTheme.typography.labelSmall, fontFamily = CairnMonoFamily, color = style.text2)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        CairnPrimaryButton(onClick = { viewModel.commitPendingImport() }, modifier = Modifier.weight(1f)) { Text("Restore All") }
                                        CairnSecondaryButton(onClick = { viewModel.dismissPendingImport() }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    SanctuarySectionCard(title = "ENCRYPTED ARCHIVE (.scb ZIP + AES-256-GCM)") {
                        Text(
                            "Recommended: compresses & encrypts your full backup into a single authenticated .scb archive (PBKDF2 600,000 rounds + AES-GCM-256) and saves a pre-import restore point before overwriting.",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                        OutlinedTextField(
                            value = encPassphrase,
                            onValueChange = { encPassphrase = it },
                            label = { Text("Archive Passphrase (min 6 chars for .scb)") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            CairnPrimaryButton(
                                onClick = {
                                    exportEncryptedArchiveLauncher.launch("cairn-backup-${DateTimeUtils.todayStr()}.scb")
                                },
                                enabled = encPassphrase.length >= 6,
                                modifier = Modifier.weight(1f)
                            ) { Text("Export .scb") }
                            CairnSecondaryButton(
                                onClick = {
                                    importEncryptedArchiveLauncher.launch(arrayOf("application/octet-stream", "*/*"))
                                },
                                enabled = encPassphrase.isNotEmpty(),
                                modifier = Modifier.weight(1f)
                            ) { Text("Decrypt & Preview") }
                        }

                        if (preImportRestorePointMs != null) {
                            val rpText = java.time.Instant.ofEpochMilli(preImportRestorePointMs!!)
                                .atZone(java.time.ZoneId.systemDefault())
                                .toLocalTime()
                                .let { "%02d:%02d".format(it.hour, it.minute) }
                            CairnSunkenBox {
                                Text(
                                    "Pre-import restore snapshot saved ($rpText)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = CairnMonoFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text
                                )
                                CairnSecondaryButton(
                                    onClick = { viewModel.restoreLastPreImportSnapshot() },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Restore Pre-Import Snapshot") }
                            }
                        }

                        HorizontalDivider(color = style.line)
                        CairnPrimaryButton(
                            onClick = { viewModel.generateEncryptedSyncToken(encPassphrase) },
                            enabled = encPassphrase.length >= 4,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Generate Encrypted Sync Token") }

                        if (syncToken.isNotBlank()) {
                            CairnSunkenBox {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        syncToken.take(64) + "...",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = CairnMonoFamily,
                                        color = style.text2,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(syncToken))
                                            viewModel.showToast("Encrypted token copied")
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(CairnIcons.Copy, contentDescription = "Copy Token", tint = style.text, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = pasteToken,
                            onValueChange = { pasteToken = it },
                            label = { Text("Paste Encrypted Sync Token to Restore") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        CairnSecondaryButton(
                            onClick = { viewModel.restoreFromEncryptedSyncToken(pasteToken, encPassphrase) },
                            enabled = pasteToken.isNotBlank() && encPassphrase.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Decrypt Token & Restore") }
                    }
                }

                item {
                    SanctuarySectionCard(title = "DATA HYGIENE & FACTORY RESET") {
                        CairnSecondaryButton(
                            onClick = { viewModel.clearDemoAndPlaceholders() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(CairnIcons.Sparkles, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Clear Placeholder / Sample Items")
                        }
                        CairnPrimaryButton(
                            onClick = { showFactoryResetConfirm = true },
                            containerColor = style.danger,
                            contentColor = style.onPrimary,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Factory Reset App State") }
                    }
                }
            }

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
                                    text = "Build Type: ${BuildConfig.BUILD_TYPE_LABEL}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.emberText
                                )
                            }
                        }
                        Text(
                            text = "Version: v${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = CairnMonoFamily,
                            color = style.text
                        )
                        Text(
                            text = "Package ID: ${BuildConfig.APPLICATION_ID}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = CairnMonoFamily,
                            color = style.text2
                        )
                        Text(
                            text = "Build Time (UTC): ${BuildConfig.BUILD_TIME_UTC}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = CairnMonoFamily,
                            color = style.text2
                        )
                        Text(
                            text = "Source Hash: ${BuildConfig.SOURCE_HASH}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = CairnMonoFamily,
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
                        Text(
                            text = "Android Install & Play Protect Note: Verified direct APK builds are signed cleanly without Play Store tracking. Android may show a standard one-time Play Protect prompt when sideloading; verify the SHA-256 fingerprint against the Build Info Line above.",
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
