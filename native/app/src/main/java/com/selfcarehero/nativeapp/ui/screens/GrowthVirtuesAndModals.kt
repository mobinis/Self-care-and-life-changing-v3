package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.JournalEntityLink
import com.selfcarehero.nativeapp.domain.JournalEntryType
import com.selfcarehero.nativeapp.domain.VirtueEngine
import com.selfcarehero.nativeapp.domain.VirtueIconKey
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.CairnSectionKicker
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle

@Composable
internal fun DigitalWellbeingModal(
    appState: AppState,
    onDismiss: () -> Unit,
    onAddApp: (name: String, ceilingMinutes: Int, isRisk: Boolean) -> Unit,
    onLogSession: (appName: String, durationMinutes: Int, isIntentional: Boolean) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var appName by remember { mutableStateOf("") }
    var ceilingStr by remember { mutableStateOf("30") }
    var isRisk by remember { mutableStateOf(true) }
    var minsStr by remember { mutableStateOf("15") }
    var intentional by remember { mutableStateOf(false) }
    var appError by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().imePadding().padding(18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Digital Wellbeing Guardrails",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                OutlinedTextField(
                    value = appName,
                    onValueChange = {
                        appName = it
                        if (appError != null) appError = null
                    },
                    label = { Text("App Name (e.g. YouTube, Social)") },
                    isError = appError != null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (appError != null) {
                    Text(appError!!, color = style.danger, style = MaterialTheme.typography.labelSmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = ceilingStr, onValueChange = { ceilingStr = it.filter(Char::isDigit) }, label = { Text("Ceiling (m)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = minsStr, onValueChange = { minsStr = it.filter(Char::isDigit) }, label = { Text("Session (m)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Checkbox(
                        checked = isRisk,
                        onCheckedChange = { isRisk = it },
                        colors = CheckboxDefaults.colors(checkedColor = style.primary, checkmarkColor = style.onPrimary, uncheckedColor = style.text2)
                    )
                    Text("Doomscroll Risk", style = MaterialTheme.typography.labelSmall, color = style.text)
                    Checkbox(
                        checked = intentional,
                        onCheckedChange = { intentional = it },
                        colors = CheckboxDefaults.colors(checkedColor = style.primary, checkmarkColor = style.onPrimary, uncheckedColor = style.text2)
                    )
                    Text("Intentional Use", style = MaterialTheme.typography.labelSmall, color = style.text)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CairnSecondaryButton(
                        onClick = {
                            if (appName.isBlank()) {
                                appError = "Enter an app name."
                            } else {
                                onAddApp(appName.trim(), ceilingStr.toIntOrNull() ?: 30, isRisk)
                                appError = null
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Track App") }
                    CairnPrimaryButton(
                        onClick = {
                            if (appName.isBlank()) {
                                appError = "Enter an app name."
                            } else {
                                onLogSession(appName.trim(), minsStr.toIntOrNull() ?: 15, intentional)
                                appError = null
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Log Session") }
                }
                HorizontalDivider(color = style.line)
                appState.screenTimeApps.forEach { app ->
                    val todayMins = appState.screenTimeSessions.filter { it.appName.equals(app.name, true) && it.date == DateTimeUtils.todayStr() }.sumOf { it.durationMinutes }
                    Text(
                        "• ${app.name}: ${todayMins}/${app.dailyCeilingMinutes}m today",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = CairnMonoFamily,
                        color = style.text2
                    )
                }
                CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Close") }
            }
        }
    }
}

@Composable
internal fun ImpactAndRelationshipsModal(
    appState: AppState,
    onDismiss: () -> Unit,
    onAddContact: (name: String, relType: String, cadenceDays: Int, channel: String) -> Unit,
    onCheckIn: (contactId: String) -> Unit,
    onLogDeed: (title: String, target: String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var contactName by remember { mutableStateOf("") }
    var cadenceStr by remember { mutableStateOf("7") }
    var deedTitle by remember { mutableStateOf("") }
    var actionError by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().imePadding().padding(18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Relationships & Daily Impact",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = deedTitle,
                        onValueChange = {
                            deedTitle = it
                            if (actionError != null) actionError = null
                        },
                        label = { Text("Log Kindness / Good Deed") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    CairnPrimaryButton(
                        onClick = {
                            if (deedTitle.isBlank()) {
                                actionError = "Enter a good deed before logging."
                            } else {
                                onLogDeed(deedTitle.trim(), "community")
                                deedTitle = ""
                                actionError = null
                            }
                        }
                    ) { Text("Log") }
                }
                HorizontalDivider(color = style.line)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = contactName,
                        onValueChange = {
                            contactName = it
                            if (actionError != null) actionError = null
                        },
                        label = { Text("Add Contact") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = cadenceStr,
                        onValueChange = { cadenceStr = it.filter(Char::isDigit) },
                        label = { Text("Days") },
                        singleLine = true,
                        modifier = Modifier.width(68.dp)
                    )
                    CairnPrimaryButton(
                        onClick = {
                            if (contactName.isBlank()) {
                                actionError = "Enter a contact name before adding."
                            } else {
                                onAddContact(contactName.trim(), "friend", cadenceStr.toIntOrNull() ?: 7, "call")
                                contactName = ""
                                actionError = null
                            }
                        }
                    ) { Text("+") }
                }
                if (actionError != null) {
                    Text(actionError!!, color = style.danger, style = MaterialTheme.typography.labelSmall)
                }
                appState.relationshipContacts.forEach { c ->
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = CairnIcons.forEmojiOrKey(c.avatarEmoji),
                                    contentDescription = null,
                                    tint = style.emberText,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(c.name, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall, color = style.text)
                            }
                            Text(
                                "Every ${c.targetCadenceDays}d • Last: ${c.lastCheckInDate.ifBlank { "Never" }}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = CairnMonoFamily,
                                color = style.text2
                            )
                        }
                        CairnSecondaryButton(
                            onClick = { onCheckIn(c.id) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Check In", fontSize = 11.sp)
                        }
                    }
                }
                CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Close") }
            }
        }
    }
}

internal fun iconForVirtue(key: VirtueIconKey): ImageVector = when (key) {
    VirtueIconKey.UTENSILS -> CairnIcons.Utensils
    VirtueIconKey.VOLUME_X -> CairnIcons.VolumeX
    VirtueIconKey.LAYOUT_GRID -> CairnIcons.LayoutGrid
    VirtueIconKey.TARGET -> CairnIcons.Target
    VirtueIconKey.COINS -> CairnIcons.Coins
    VirtueIconKey.HAMMER -> CairnIcons.Hammer
    VirtueIconKey.SHIELD_CHECK -> CairnIcons.ShieldCheck
    VirtueIconKey.SCALE -> CairnIcons.Scale
    VirtueIconKey.GAUGE -> CairnIcons.Gauge
    VirtueIconKey.SPARKLES -> CairnIcons.Sparkles
    VirtueIconKey.WAVES -> CairnIcons.Waves
    VirtueIconKey.HEART_HANDSHAKE -> CairnIcons.HeartHandshake
    VirtueIconKey.COMPASS -> CairnIcons.Compass
}

// === HUB 12: FRANKLIN VIRTUES (SHARED ACROSS GROWTH & REFLECT) ===
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FranklinVirtuesHubSection(
    appState: AppState,
    today: String,
    viewModel: SanctuaryViewModel,
    onNavigate: (SanctuaryRoute) -> Unit = {}
) {
    val style = LocalSanctuaryStyle.current
    val records = appState.virtueRecords.orEmpty()
    val todayRecord = remember(records, today) { records.firstOrNull { it.date == today } }
    val todayVirtues = todayRecord?.virtues.orEmpty()
    val markedCount = todayVirtues.values.count { it }
    val matrix = remember(records, today) { VirtueEngine.buildFranklinWeeklyMatrix(records, today) }
    val focus = matrix.focusVirtue
    var viewMode by rememberSaveable { mutableStateOf("daily") }
    var reflectionText by rememberSaveable(todayRecord?.eveningReflection) {
        mutableStateOf(todayRecord?.eveningReflection ?: "")
    }

    Column(verticalArrangement = Arrangement.spacedBy(style.listSpacing)) {
        SanctuarySectionCard(title = "FRANKLIN 13-VIRTUE LEDGER ($markedCount/13 TODAY)") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = CairnIcons.Scale,
                    contentDescription = null,
                    tint = style.emberText,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Week ${focus.cycleWeek}/13 (Cycle ${focus.quarterCycle}/4) · ${matrix.adherencePct}% 7-day adherence",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = CairnMonoFamily,
                    color = style.text2,
                    modifier = Modifier.weight(1f)
                )
            }

            CairnSunkenBox(borderColor = style.ember.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = iconForVirtue(focus.virtue.iconKey),
                        contentDescription = null,
                        tint = style.emberText,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "WEEK ${focus.cycleWeek} FOCUS: ${focus.virtue.name.uppercase()}",
                            style = CairnSectionKicker,
                            color = style.emberText
                        )
                        Text(
                            text = focus.virtue.motto,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                    }
                }
                Text(
                    text = "Golden Mean: ${focus.virtue.goldenMean}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = CairnMonoFamily,
                    color = style.text
                )
                Text(
                    text = "Why & Science: ${focus.virtue.psychologicalMechanism}",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
                Text(
                    text = "If-Then Cue: ${focus.virtue.implementationCue}",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.emberText
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CairnSecondaryButton(
                        onClick = {
                            viewModel.openJournalWithLink(
                                JournalEntityLink("virtue", focus.virtue.key, focus.virtue.name),
                                JournalEntryType.EVENING_WIND_DOWN.id
                            )
                            onNavigate(SanctuaryRoute.REFLECT)
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) { Text("Reflect in Journal", style = MaterialTheme.typography.labelSmall) }
                    CairnSecondaryButton(
                        onClick = {
                            viewModel.addLearnedItem(
                                title = "Virtue: ${focus.virtue.name}",
                                takeaway = "${focus.virtue.motto} — ${focus.virtue.implementationCue}",
                                pillarId = "mind",
                                category = "Character",
                                prompt = "How does ${focus.virtue.name} avoid both excess and deficiency?",
                                answer = focus.virtue.goldenMean
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) { Text("Save Principle", style = MaterialTheme.typography.labelSmall) }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(
                    "daily" to "Daily Examination",
                    "matrix" to "7-Day Matrix (${matrix.totalMarks}/${matrix.possibleMarks})"
                ).forEach { (id, label) ->
                    val active = viewMode == id
                    CairnSelectChip(
                        label = label,
                        selected = active,
                        onClick = { viewMode = id },
                        isEmberHighlight = true,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .semantics {
                                role = Role.Tab
                                selected = active
                            }
                    )
                }
            }

            if (viewMode == "daily") {
                VirtueEngine.FRANKLIN_VIRTUES.forEach { v ->
                    val isOn = todayVirtues[v.key] == true
                    val isFocus = v.key == focus.virtue.key
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clip(RoundedCornerShape(style.controlCorner))
                            .clickable { viewModel.toggleVirtue(v.key) },
                        shape = RoundedCornerShape(style.controlCorner),
                        color = if (isOn) style.emberSoft else style.surfaceSunken,
                        border = BorderStroke(
                            1.dp,
                            when {
                                isOn -> style.ember.copy(alpha = 0.65f)
                                isFocus -> style.ember.copy(alpha = 0.35f)
                                else -> style.line
                            }
                        ),
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = iconForVirtue(v.iconKey),
                                contentDescription = null,
                                tint = if (isOn || isFocus) style.emberText else style.text2,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${v.order.toString().padStart(2, '0')}. ${v.name}${if (isFocus) " · Focus" else ""}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text
                                )
                                Text(
                                    text = v.motto,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2
                                )
                            }
                            if (isOn) {
                                Icon(
                                    CairnIcons.Check,
                                    contentDescription = "Practiced",
                                    tint = style.emberText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = buildString {
                        append("7-Day Matrix (${matrix.totalMarks}/${matrix.possibleMarks} · ${matrix.adherencePct}%)")
                        matrix.strongestVirtueKey?.let { append(" · Strongest: ${VirtueEngine.findVirtue(it).name}") }
                        matrix.growthEdgeVirtueKey?.let { append(" · Growth edge: ${VirtueEngine.findVirtue(it).name}") }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = CairnMonoFamily,
                    color = style.text2
                )
                matrix.rows.forEach { row ->
                    CairnSunkenBox(
                        borderColor = if (row.isFocusVirtue) style.ember.copy(alpha = 0.45f) else style.line
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { viewModel.toggleVirtue(row.virtue.key) },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = iconForVirtue(row.virtue.iconKey),
                                    contentDescription = null,
                                    tint = if (row.isFocusVirtue) style.emberText else style.text2,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = row.virtue.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text
                                )
                            }
                            Text(
                                text = row.dayMarks.joinToString(" ") { if (it) "●" else "○" } + " (${row.daysUpheld}/7)",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = CairnMonoFamily,
                                color = if (row.dayMarks.lastOrNull() == true) style.emberText else style.text2
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = style.line)
            Text(
                text = "EVENING SELF-EXAMINATION (WHAT GOOD HAVE I DONE TODAY?)",
                style = CairnSectionKicker,
                color = style.text2
            )
            OutlinedTextField(
                value = reflectionText,
                onValueChange = { reflectionText = it },
                label = { Text("Note one win or slip in today's virtue practice") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            CairnPrimaryButton(
                onClick = { viewModel.saveVirtueReflection(reflectionText) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Evening Examination (+15 XP)")
            }
        }
    }
}
