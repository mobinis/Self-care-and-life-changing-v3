package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.CircadianSleepEngine
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.JournalEntityLink
import com.selfcarehero.nativeapp.domain.JournalEntryType
import com.selfcarehero.nativeapp.domain.RelationshipContact
import com.selfcarehero.nativeapp.domain.ScreenTimeAppUsage
import com.selfcarehero.nativeapp.ui.*
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.components.ContactCadenceRing
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.CairnSectionKicker
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import kotlin.math.max
import kotlin.math.roundToInt

private data class ContactScheduleTarget(
    val contact: RelationshipContact
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DigitalWellbeingFullHubSection(
    appState: AppState,
    viewModel: SanctuaryViewModel,
    onNavigate: (SanctuaryRoute) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val today = remember { DateTimeUtils.todayStr() }
    val nowMins = remember { DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr()) }
    val circadian = remember(appState.circadianConfig, nowMins) {
        CircadianSleepEngine.evaluateCircadianStatus(nowMins, appState.circadianConfig)
    }

    var showAddAppDialog by remember { mutableStateOf(false) }
    var customLogApp by remember { mutableStateOf<ScreenTimeAppUsage?>(null) }
    var confirmDeleteAppId by remember { mutableStateOf<String?>(null) }

    val todaySessions = remember(appState.screenTimeSessions, today) {
        appState.screenTimeSessions.filter { it.date == today }
    }
    val totalTodayMins = remember(todaySessions) { todaySessions.sumOf { it.durationMinutes } }
    val totalCeiling = remember(appState.screenTimeApps) {
        appState.screenTimeApps.sumOf { it.dailyCeilingMinutes }.coerceAtLeast(30)
    }
    val unplannedSlips = remember(todaySessions) { todaySessions.count { !it.isIntentional } }
    val intentionalPct = remember(todaySessions) {
        if (todaySessions.isEmpty()) 100
        else {
            val intMins = todaySessions.filter { it.isIntentional }.sumOf { it.durationMinutes }
            val allMins = max(1, todaySessions.sumOf { it.durationMinutes })
            ((intMins.toDouble() / allMins) * 100.0).roundToInt()
        }
    }
    val nearCeilingApps = remember(appState.screenTimeApps, todaySessions) {
        appState.screenTimeApps.filter { app ->
            val used = todaySessions.filter { it.appName.equals(app.name, ignoreCase = true) }
                .sumOf { it.durationMinutes }
            app.dailyCeilingMinutes > 0 && (used.toDouble() / app.dailyCeilingMinutes) >= 0.8
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(style.listSpacing)) {
        // Header + 2x2 KPIs
        CairnCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Digital Wellbeing & Screen Guardrails",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "Keep recreational phone use inside calm daily ceilings and protect evening rest.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                }
                CairnPrimaryButton(
                    onClick = { showAddAppDialog = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text("+ Track App", fontSize = 12.sp, maxLines = 1, softWrap = false)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CairnSunkenBox(modifier = Modifier.weight(1f), contentPadding = PaddingValues(10.dp)) {
                    Text("SCREEN / CEILING", style = CairnSectionKicker, color = style.text2)
                    Text(
                        text = "${totalTodayMins}m / ${totalCeiling}m",
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = CairnMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = if (totalTodayMins > totalCeiling) style.danger else style.emberText
                    )
                }
                CairnSunkenBox(modifier = Modifier.weight(1f), contentPadding = PaddingValues(10.dp)) {
                    Text("UNPLANNED SLIPS", style = CairnSectionKicker, color = style.text2)
                    Text(
                        text = "$unplannedSlips today",
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = CairnMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = if (unplannedSlips > 0) style.danger else style.ok
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CairnSunkenBox(modifier = Modifier.weight(1f), contentPadding = PaddingValues(10.dp)) {
                    Text("INTENTIONAL %", style = CairnSectionKicker, color = style.text2)
                    Text(
                        text = "$intentionalPct%",
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = CairnMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = style.text
                    )
                }
                CairnSunkenBox(modifier = Modifier.weight(1f), contentPadding = PaddingValues(10.dp)) {
                    Text("CURFEW / WAKE", style = CairnSectionKicker, color = style.text2)
                    Text(
                        text = "${CircadianSleepEngine.formatMinutes(circadian.windows.melatoninStartMins)} / ${appState.circadianConfig.wakeTimeStr}",
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = CairnMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = style.text
                    )
                }
            }
        }

        // >= 80% Ceiling Alert Banner
        if (nearCeilingApps.isNotEmpty()) {
            CairnCard(
                color = style.emberSoft,
                borderColor = style.ember.copy(alpha = 0.5f)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(CairnIcons.AlertTriangle, contentDescription = null, tint = style.emberText, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Approaching Daily Ceiling: ${nearCeilingApps.joinToString { it.name }}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                }
                Text(
                    text = "You have used at least 80% of your daily allowance. Pause for an urge check-in or shift into a focused sprint.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnPrimaryButton(
                        onClick = { onNavigate(SanctuaryRoute.URGE) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Urge Surf", maxLines = 1)
                    }
                    CairnSecondaryButton(
                        onClick = { viewModel.openFocusSession() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Focus Sprint", maxLines = 1)
                    }
                }
            }
        }

        // Circadian Chronobiology & Sleep Anchor card
        CairnCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(CairnIcons.Moon, contentDescription = null, tint = style.emberText, modifier = Modifier.size(18.dp))
                    Text(
                        text = circadian.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                }
                CairnTagBadge(text = circadian.currentTimeStr, isEmber = true)
            }
            Text(
                text = circadian.recommendation,
                style = MaterialTheme.typography.bodySmall,
                color = style.text2
            )
            Text(
                text = "Caffeine cutoff ${CircadianSleepEngine.formatMinutes(circadian.windows.caffeineCutoffMins)} · Screen wind-down ${CircadianSleepEngine.formatMinutes(circadian.windows.melatoninStartMins)}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = CairnMonoFamily,
                color = style.emberText
            )
        }

        // App Guardrails
        CairnCard {
            Text(
                text = "APP GUARDRAILS & QUICK LOG",
                style = CairnSectionKicker,
                color = style.text2
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    Triple("Social Feeds", 25, true),
                    Triple("Short Video", 15, true),
                    Triple("News & Forums", 20, false)
                ).forEach { (presetName, ceiling, risk) ->
                    if (appState.screenTimeApps.none { it.name.equals(presetName, ignoreCase = true) }) {
                        CairnSecondaryButton(
                            onClick = { viewModel.addScreenTimeApp(presetName, ceiling, risk) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("+ $presetName (${ceiling}m)", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            if (appState.screenTimeApps.isEmpty()) {
                Text(
                    text = "No monitored apps yet. Tap + Track App or add a preset above to set clear daily screen limits.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            } else {
                appState.screenTimeApps.forEach { app ->
                    val usedToday = todaySessions.filter { it.appName.equals(app.name, ignoreCase = true) }
                        .sumOf { it.durationMinutes }
                    val ratio = (usedToday.toFloat() / max(1, app.dailyCeilingMinutes)).coerceIn(0f, 1f)
                    val overLimit = usedToday > app.dailyCeilingMinutes
                    CairnSunkenBox(
                        borderColor = if (overLimit) style.danger.copy(alpha = 0.5f) else style.line
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(app.name, fontWeight = FontWeight.SemiBold, color = style.text)
                                    if (app.isDoomscrollRisk) {
                                        CairnTagBadge(text = "Doomscroll Risk", isEmber = true)
                                    }
                                }
                                Text(
                                    text = "$usedToday / ${app.dailyCeilingMinutes} min today",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = CairnMonoFamily,
                                    color = if (overLimit) style.danger else style.text2
                                )
                            }
                            if (confirmDeleteAppId == app.id) {
                                CairnSecondaryButton(
                                    onClick = {
                                        viewModel.deleteScreenTimeApp(app.id)
                                        confirmDeleteAppId = null
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text("Confirm", color = style.danger, style = MaterialTheme.typography.labelSmall)
                                }
                            } else {
                                IconButton(
                                    onClick = { confirmDeleteAppId = app.id },
                                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                ) {
                                    Icon(CairnIcons.Trash2, contentDescription = "Delete ${app.name}", tint = style.danger, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        LinearProgressIndicator(
                            progress = { ratio },
                            color = if (overLimit) style.danger else if (ratio >= 0.8f) style.ember else style.ok,
                            trackColor = style.lineStrong,
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                        )

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            CairnSecondaryButton(
                                onClick = { viewModel.logScreenTimeSession(app.name, 10, false, "Quick unplanned log") },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) { Text("+10m Slip", style = MaterialTheme.typography.labelSmall) }
                            CairnSecondaryButton(
                                onClick = { viewModel.logScreenTimeSession(app.name, 15, true, "Intentional check-in") },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) { Text("+15m Intentional", style = MaterialTheme.typography.labelSmall) }
                            CairnPrimaryButton(
                                onClick = { customLogApp = app },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) { Text("Custom Session", fontSize = 11.sp) }
                        }
                    }
                }
            }
        }

        // Recent Sessions Feed
        CairnCard {
            Text(
                text = "RECENT SCREEN-TIME SESSIONS",
                style = CairnSectionKicker,
                color = style.text2
            )
            if (appState.screenTimeSessions.isEmpty()) {
                Text(
                    text = "No screen-time sessions logged yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            } else {
                appState.screenTimeSessions.take(10).forEach { sess ->
                    CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(sess.appName, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall, color = style.text)
                                    CairnTagBadge(
                                        text = if (sess.isIntentional) "Intentional" else "Slip",
                                        isEmber = !sess.isIntentional
                                    )
                                }
                                Text(
                                    text = "${sess.date} · ${sess.durationMinutes}m${sess.triggerCue?.takeIf { it.isNotBlank() }?.let { " · Cue: $it" } ?: ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = CairnMonoFamily,
                                    color = style.text2
                                )
                                if (!sess.notes.isNullOrBlank()) {
                                    Text(sess.notes, style = MaterialTheme.typography.labelSmall, color = style.text)
                                }
                            }
                            IconButton(
                                onClick = { viewModel.deleteScreenTimeSession(sess.id) },
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(CairnIcons.Trash2, contentDescription = "Delete session ${sess.appName}", tint = style.danger, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddAppDialog) {
        var appName by remember { mutableStateOf("") }
        var ceilingStr by remember { mutableStateOf("25") }
        var doomscrollRisk by remember { mutableStateOf(true) }
        var appError by remember { mutableStateOf<String?>(null) }

        Dialog(onDismissRequest = { showAddAppDialog = false }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.lineStrong),
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Track App Guardrail",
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
                        label = { Text("App Name (e.g. YouTube, Instagram)") },
                        isError = appError != null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    appError?.let { err ->
                        Text(err, color = style.danger, style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedTextField(
                        value = ceilingStr,
                        onValueChange = { ceilingStr = it.filter(Char::isDigit) },
                        label = { Text("Daily Ceiling (minutes)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { doomscrollRisk = !doomscrollRisk },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = doomscrollRisk,
                            onCheckedChange = { doomscrollRisk = it },
                            colors = CheckboxDefaults.colors(checkedColor = style.ember)
                        )
                        Text("Flag as high doomscroll risk", style = MaterialTheme.typography.bodySmall, color = style.text)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(onClick = { showAddAppDialog = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        CairnPrimaryButton(
                            onClick = {
                                val mins = ceilingStr.toIntOrNull()
                                when {
                                    appName.isBlank() -> appError = "Enter an app name."
                                    mins == null || mins < 5 -> appError = "Set a daily ceiling of at least 5 minutes."
                                    else -> {
                                        viewModel.addScreenTimeApp(appName.trim(), mins, doomscrollRisk)
                                        showAddAppDialog = false
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Save") }
                    }
                }
            }
        }
    }

    customLogApp?.let { targetApp ->
        var minsStr by remember { mutableStateOf("15") }
        var isIntentional by remember { mutableStateOf(false) }
        var triggerCue by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        var logError by remember { mutableStateOf<String?>(null) }

        Dialog(onDismissRequest = { customLogApp = null }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.lineStrong),
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Log Session: ${targetApp.name}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    OutlinedTextField(
                        value = minsStr,
                        onValueChange = {
                            minsStr = it.filter(Char::isDigit)
                            if (logError != null) logError = null
                        },
                        label = { Text("Duration (minutes)") },
                        isError = logError != null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    logError?.let { err ->
                        Text(err, color = style.danger, style = MaterialTheme.typography.labelSmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CairnSelectChip(
                            label = "Intentional",
                            selected = isIntentional,
                            onClick = { isIntentional = true },
                            isEmberHighlight = true
                        )
                        CairnSelectChip(
                            label = "Unplanned Slip",
                            selected = !isIntentional,
                            onClick = { isIntentional = false },
                            isEmberHighlight = true
                        )
                    }
                    OutlinedTextField(
                        value = triggerCue,
                        onValueChange = { triggerCue = it },
                        label = { Text("Trigger Cue (e.g. boredom, waiting, stress)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(onClick = { customLogApp = null }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        CairnPrimaryButton(
                            onClick = {
                                val mins = minsStr.toIntOrNull()
                                if (mins == null || mins <= 0) {
                                    logError = "Enter minutes greater than 0."
                                } else {
                                    viewModel.logScreenTimeSession(
                                        appName = targetApp.name,
                                        durationMinutes = mins,
                                        isIntentional = isIntentional,
                                        triggerCue = triggerCue.trim().takeIf { it.isNotBlank() },
                                        notes = notes.trim().takeIf { it.isNotBlank() }
                                    )
                                    customLogApp = null
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Log") }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ImpactAndRelationshipsFullHubSection(
    appState: AppState,
    viewModel: SanctuaryViewModel,
    onNavigate: (SanctuaryRoute) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val today = remember { DateTimeUtils.todayStr() }
    var circleFilter by rememberSaveable { mutableStateOf("all") }
    var showAddContactDialog by remember { mutableStateOf(false) }
    var scheduleContactTarget by remember { mutableStateOf<ContactScheduleTarget?>(null) }

    // Kindness composer state
    var deedTitle by remember { mutableStateOf("") }
    var recipientType by remember { mutableStateOf("friend") }
    var recipientName by remember { mutableStateOf("") }
    var impactRating by remember { mutableIntStateOf(4) }
    var deedNotes by remember { mutableStateOf("") }
    var deedError by remember { mutableStateOf<String?>(null) }

    val deedsToday = remember(appState.impactDeeds, appState.goodDeeds, today) {
        max(appState.impactDeeds.count { it.date == today }, appState.goodDeeds.count { it.d == today })
    }
    val totalImpactPoints = remember(appState.impactDeeds) {
        appState.impactDeeds.sumOf { it.impactRating }
    }
    val overdueContactsCount = remember(appState.relationshipContacts, today) {
        appState.relationshipContacts.count { c ->
            c.lastCheckInDate.isBlank() || DateTimeUtils.daysBetween(c.lastCheckInDate, today) >= c.targetCadenceDays
        }
    }
    val totalCheckIns = remember(appState.relationshipContacts) {
        appState.relationshipContacts.sumOf { it.totalCheckIns }
    }

    val filteredContacts = remember(appState.relationshipContacts, circleFilter, today) {
        appState.relationshipContacts.filter { c ->
            val isOverdue = c.lastCheckInDate.isBlank() ||
                DateTimeUtils.daysBetween(c.lastCheckInDate, today) >= c.targetCadenceDays
            when (circleFilter) {
                "overdue" -> isOverdue
                "favorites" -> c.isFavorite == true
                "family", "friends", "work" -> {
                    val norm = if (circleFilter == "friends") "friend" else circleFilter
                    c.relationshipType.equals(norm, ignoreCase = true) ||
                        c.relationshipType.equals(circleFilter, ignoreCase = true)
                }
                else -> true
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(style.listSpacing)) {
        // Header + 2x2 KPIs
        CairnCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Impact & Relationships",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "Nurture key relationships on steady cadences and record thoughtful deeds.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                }
                CairnPrimaryButton(
                    onClick = { showAddContactDialog = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text("+ Contact", fontSize = 12.sp, maxLines = 1, softWrap = false)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CairnSunkenBox(modifier = Modifier.weight(1f), contentPadding = PaddingValues(10.dp)) {
                    Text("DEEDS TODAY", style = CairnSectionKicker, color = style.text2)
                    Text(
                        text = "$deedsToday logged",
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = CairnMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = style.emberText
                    )
                }
                CairnSunkenBox(modifier = Modifier.weight(1f), contentPadding = PaddingValues(10.dp)) {
                    Text("IMPACT POINTS", style = CairnSectionKicker, color = style.text2)
                    Text(
                        text = "$totalImpactPoints pts",
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = CairnMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = style.text
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CairnSunkenBox(modifier = Modifier.weight(1f), contentPadding = PaddingValues(10.dp)) {
                    Text("OVERDUE CONTACTS", style = CairnSectionKicker, color = style.text2)
                    Text(
                        text = "$overdueContactsCount due",
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = CairnMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = if (overdueContactsCount > 0) style.danger else style.ok
                    )
                }
                CairnSunkenBox(modifier = Modifier.weight(1f), contentPadding = PaddingValues(10.dp)) {
                    Text("TOTAL CHECK-INS", style = CairnSectionKicker, color = style.text2)
                    Text(
                        text = "$totalCheckIns",
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = CairnMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = style.text
                    )
                }
            }
        }

        // Relationship Circle Card
        CairnCard {
            Text(
                text = "RELATIONSHIP CIRCLE",
                style = CairnSectionKicker,
                color = style.text2
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "all" to "All (${appState.relationshipContacts.size})",
                    "overdue" to "Overdue ($overdueContactsCount)",
                    "favorites" to "Favorites",
                    "family" to "Family",
                    "friends" to "Friends",
                    "work" to "Work"
                ).forEach { (id, label) ->
                    CairnSelectChip(
                        label = label,
                        selected = circleFilter == id,
                        onClick = { circleFilter = id },
                        isEmberHighlight = true
                    )
                }
            }

            if (filteredContacts.isEmpty()) {
                Text(
                    text = "No contacts match this view yet. Add someone important to keep regular touchpoints.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            } else {
                filteredContacts.forEach { contact ->
                    val daysSince = if (contact.lastCheckInDate.isBlank()) contact.targetCadenceDays
                    else DateTimeUtils.daysBetween(contact.lastCheckInDate, today).coerceAtLeast(0)
                    val daysRemaining = contact.targetCadenceDays - daysSince
                    val isOverdue = daysRemaining <= 0

                    CairnSunkenBox(
                        borderColor = if (isOverdue) style.ember.copy(alpha = 0.55f) else style.line
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ContactCadenceRing(
                                daysSince = daysSince,
                                targetCadenceDays = contact.targetCadenceDays,
                                isOverdue = isOverdue,
                                size = 40.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(contact.name, fontWeight = FontWeight.SemiBold, color = style.text)
                                    CairnTagBadge(text = contact.relationshipType.replaceFirstChar { it.uppercase() })
                                    if (isOverdue) {
                                        CairnTagBadge(text = "Overdue", isEmber = true)
                                    }
                                }
                                Text(
                                    text = buildString {
                                        append("Every ${contact.targetCadenceDays}d · ${contact.preferredChannel} · ${contact.totalCheckIns} check-ins")
                                        if (isOverdue) append(" · Due now")
                                        else append(" · ${daysRemaining}d left")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = CairnMonoFamily,
                                    color = style.text2
                                )
                            }
                            IconButton(
                                onClick = { viewModel.setRelationshipFavorite(contact.id, contact.isFavorite != true) },
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(
                                    imageVector = CairnIcons.Heart,
                                    contentDescription = if (contact.isFavorite == true) "Unfavorite ${contact.name}" else "Favorite ${contact.name}",
                                    tint = if (contact.isFavorite == true) style.ember else style.text3,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("call" to "Call", "text" to "Text", "coffee" to "Coffee", "in_person" to "In Person").forEach { (ch, label) ->
                                CairnSecondaryButton(
                                    onClick = { viewModel.checkInRelationshipContact(contact.id, ch) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            CairnSecondaryButton(
                                onClick = { viewModel.openWarmConnectionSheet(contact.id) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(CairnIcons.Sparkles, contentDescription = null, tint = style.categoryPalette("relationships").main, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Draft Note", style = MaterialTheme.typography.labelSmall)
                            }
                            CairnSecondaryButton(
                                onClick = { scheduleContactTarget = ContactScheduleTarget(contact) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(CairnIcons.Calendar, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Schedule", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        // Daily Kindness & Impact Composer
        CairnCard {
            Text(
                text = "DAILY KINDNESS & IMPACT COMPOSER",
                style = CairnSectionKicker,
                color = style.text2
            )
            OutlinedTextField(
                value = deedTitle,
                onValueChange = {
                    deedTitle = it
                    if (deedError != null) deedError = null
                },
                label = { Text("Positive act or kindness deed") },
                isError = deedError != null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            deedError?.let { err ->
                Text(err, color = style.danger, style = MaterialTheme.typography.labelSmall)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("friend", "family", "colleague", "community", "self").forEach { type ->
                    CairnSelectChip(
                        label = type.replaceFirstChar { it.uppercase() },
                        selected = recipientType == type,
                        onClick = { recipientType = type },
                        isEmberHighlight = true
                    )
                }
            }
            OutlinedTextField(
                value = recipientName,
                onValueChange = { recipientName = it },
                label = { Text("Recipient name (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Impact:", style = MaterialTheme.typography.labelMedium, color = style.text2)
                (1..5).forEach { r ->
                    CairnSelectChip(
                        label = "$r",
                        selected = impactRating == r,
                        onClick = { impactRating = r },
                        isEmberHighlight = true
                    )
                }
            }
            OutlinedTextField(
                value = deedNotes,
                onValueChange = { deedNotes = it },
                label = { Text("Reflection note (optional)") },
                modifier = Modifier.fillMaxWidth()
            )
            CairnPrimaryButton(
                onClick = {
                    if (deedTitle.isBlank()) {
                        deedError = "Describe your act of kindness or contribution."
                    } else {
                        viewModel.logImpactOrGoodDeed(
                            title = deedTitle.trim(),
                            target = recipientType,
                            recipientName = recipientName.trim().takeIf { it.isNotBlank() },
                            notes = deedNotes.trim().takeIf { it.isNotBlank() },
                            impactRating = impactRating
                        )
                        deedTitle = ""
                        recipientName = ""
                        deedNotes = ""
                        deedError = null
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Log Deed (+15 XP · Syncs Targets)")
            }

            if (appState.impactDeeds.isNotEmpty()) {
                HorizontalDivider(color = style.line)
                Text("RECENT IMPACT LEDGER", style = CairnSectionKicker, color = style.text2)
                appState.impactDeeds.take(6).forEach { imp ->
                    CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(imp.title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall, color = style.text)
                                Text(
                                    text = "${imp.date} · ${imp.recipientName ?: imp.recipientType} · Rating ${imp.impactRating}/5",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = CairnMonoFamily,
                                    color = style.text2
                                )
                            }
                            CairnSecondaryButton(
                                onClick = {
                                    viewModel.openJournalWithLink(
                                        JournalEntityLink("impact", imp.id, imp.title),
                                        JournalEntryType.DAILY_REFLECTION.id
                                    )
                                    onNavigate(SanctuaryRoute.REFLECT)
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                            ) { Text("Journal", style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                }
            }
        }
    }

    if (showAddContactDialog) {
        var name by remember { mutableStateOf("") }
        var relType by remember { mutableStateOf("friend") }
        var cadenceStr by remember { mutableStateOf("7") }
        var channel by remember { mutableStateOf("call") }
        var contactError by remember { mutableStateOf<String?>(null) }

        Dialog(onDismissRequest = { showAddContactDialog = false }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.lineStrong),
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Add Relationship Contact",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            if (contactError != null) contactError = null
                        },
                        label = { Text("Name") },
                        isError = contactError != null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    contactError?.let { err ->
                        Text(err, color = style.danger, style = MaterialTheme.typography.labelSmall)
                    }
                    Text("CIRCLE", style = CairnSectionKicker, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("family", "friend", "work", "mentor").forEach { rt ->
                            CairnSelectChip(
                                label = rt.replaceFirstChar { it.uppercase() },
                                selected = relType == rt,
                                onClick = { relType = rt },
                                isEmberHighlight = true
                            )
                        }
                    }
                    OutlinedTextField(
                        value = cadenceStr,
                        onValueChange = { cadenceStr = it.filter(Char::isDigit) },
                        label = { Text("Check-in cadence (days)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("PREFERRED CHANNEL", style = CairnSectionKicker, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("call", "text", "coffee", "in_person").forEach { ch ->
                            CairnSelectChip(
                                label = ch.replace('_', ' '),
                                selected = channel == ch,
                                onClick = { channel = ch },
                                isEmberHighlight = true
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(onClick = { showAddContactDialog = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        CairnPrimaryButton(
                            onClick = {
                                if (name.isBlank()) {
                                    contactError = "Enter a name for this contact."
                                } else {
                                    viewModel.addRelationshipContact(
                                        name = name.trim(),
                                        relType = relType,
                                        cadenceDays = (cadenceStr.toIntOrNull() ?: 7).coerceAtLeast(1),
                                        channel = channel
                                    )
                                    showAddContactDialog = false
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Save") }
                    }
                }
            }
        }
    }

    scheduleContactTarget?.let { target ->
        val c = target.contact
        ScheduleEntityBlockDialog(
            title = "Check in with ${c.name}",
            defaultDate = today,
            defaultTime = "18:00",
            defaultDurationMinutes = 20,
            onDismiss = { scheduleContactTarget = null },
            onConfirm = { date, time, dur, withReminder ->
                viewModel.scheduleEntityTimeBlockAndReminder(
                    title = "Check in with ${c.name}",
                    category = "social",
                    dateStr = date,
                    startTime = time,
                    durationMinutes = dur,
                    linkedEntityType = "relationship",
                    linkedEntityId = c.id,
                    createReminder = withReminder
                )
                scheduleContactTarget = null
            }
        )
    }
}
