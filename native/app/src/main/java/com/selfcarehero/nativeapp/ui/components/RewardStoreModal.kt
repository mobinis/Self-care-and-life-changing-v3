package com.selfcarehero.nativeapp.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.GamificationAndRewardEngine
import com.selfcarehero.nativeapp.domain.RewardItem
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.theme.performIfEnabled

private val REWARD_CATEGORIES = listOf(
    "all" to "All",
    "utility" to "Utilities",
    "ritual" to "Rituals",
    "treat" to "Treats",
    "milestone" to "Milestones"
)

private val REWARD_ICON_OPTIONS = listOf(
    "☕" to "Tea / Coffee",
    "🌿" to "Rest / Nature",
    "🛡️" to "Shield",
    "🎬" to "Media",
    "🌅" to "Slow Morning",
    "📖" to "Reading",
    "✨" to "Spark"
)

private val COOLDOWN_PRESETS = listOf(
    0 to "No Cooldown",
    12 to "12h",
    24 to "24h",
    72 to "72h"
)

private val PACE_PRESETS = listOf(
    Triple("Gentle", 100, 200),
    Triple("Balanced", 150, 300),
    Triple("Deep", 225, 450)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RewardStoreModal(
    viewModel: SanctuaryViewModel,
    onDismiss: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val appState by viewModel.appState.collectAsState()

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surfaceRaised,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .imePadding()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(style.controlCorner),
                            color = style.emberSoft,
                            border = BorderStroke(1.dp, style.ember.copy(alpha = 0.35f)),
                            tonalElevation = 0.dp
                        ) {
                            Box(
                                modifier = Modifier.padding(9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = CairnIcons.Coins,
                                    contentDescription = null,
                                    tint = style.emberText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Reward Store",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text,
                                modifier = Modifier.semantics { heading() }
                            )
                            Text(
                                text = "Trade earned coins for restorative breaks & streak shields.",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(style.controlCorner))
                            .clickable(role = Role.Button, onClick = onDismiss)
                            .semantics { contentDescription = "Close Reward Store" },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = CairnIcons.X,
                            contentDescription = null,
                            tint = style.text2,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                HorizontalDivider(color = style.line)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    RewardStoreBodyContent(
                        appState = appState,
                        viewModel = viewModel
                    )
                }

                HorizontalDivider(color = style.line)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    CairnSecondaryButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Close")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RewardStoreBodyContent(
    appState: AppState,
    viewModel: SanctuaryViewModel,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val haptic = LocalHapticFeedback.current
    val today = remember { DateTimeUtils.todayStr() }
    val pace = remember(appState, today) {
        GamificationAndRewardEngine.computeDailyPaceStatus(appState, today)
    }

    var selectedCategory by rememberSaveable { mutableStateOf("all") }
    var showPaceSettings by rememberSaveable { mutableStateOf(false) }
    var showHistory by rememberSaveable { mutableStateOf(false) }
    var showEditorDialog by rememberSaveable { mutableStateOf(false) }
    var editingReward by remember { mutableStateOf<RewardItem?>(null) }
    var confirmDeleteRewardId by remember { mutableStateOf<String?>(null) }

    val nowMs = System.currentTimeMillis()
    val filteredRewards = remember(appState.rewardShop, selectedCategory) {
        if (selectedCategory == "all") appState.rewardShop
        else appState.rewardShop.filter { (it.category ?: "treat") == selectedCategory }
    }
    val history = appState.rewardHistory.orEmpty()
    val shieldUsedToday = today in appState.usedRestDays

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Balance, Shields & Vault Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CairnSunkenBox(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(10.dp),
                borderColor = style.ember.copy(alpha = 0.35f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(CairnIcons.Coins, contentDescription = null, tint = style.emberText, modifier = Modifier.size(14.dp))
                    Text("Balance", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                }
                Text(
                    text = "${appState.coins} coins",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = CairnMonoFamily),
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
            }
            CairnSunkenBox(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(CairnIcons.ShieldCheck, contentDescription = null, tint = style.ok, modifier = Modifier.size(14.dp))
                    Text("Rest shields", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                }
                Text(
                    text = "${appState.restDayTokens} active",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = CairnMonoFamily),
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
            }
            if (appState.penaltyVaultCoins > 0) {
                CairnSunkenBox(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(CairnIcons.Lock, contentDescription = null, tint = style.warn, modifier = Modifier.size(14.dp))
                        Text("Vault", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                    }
                    Text(
                        text = "${appState.penaltyVaultCoins} staked",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = CairnMonoFamily),
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                }
            }
        }

        // 2. Daily XP Limiter Pace Card (Anti-Burnout Pacing)
        CairnSunkenBox(contentPadding = PaddingValues(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Daily XP pace", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                    Text(
                        text = "${pace.awardedXpToday} / ${pace.softCap} XP · ${pace.tierLabel} (${pace.multiplierPercent}%)",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = CairnMonoFamily),
                        fontWeight = FontWeight.SemiBold,
                        color = if (pace.isCapReached) style.warn else style.emberText
                    )
                }
                CairnSecondaryButton(
                    onClick = { showPaceSettings = !showPaceSettings },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(if (showPaceSettings) "Hide Caps" else "Pace Caps", style = MaterialTheme.typography.labelSmall)
                }
            }

            val frac = (pace.awardedXpToday.toFloat() / pace.hardCap.coerceAtLeast(1)).coerceIn(0f, 1f)
            val softMarkerFrac = (pace.softCap.toFloat() / pace.hardCap.coerceAtLeast(1)).coerceIn(0.1f, 0.9f)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .semantics {
                        contentDescription = "Daily XP pace ${pace.awardedXpToday} of ${pace.hardCap} max XP, currently ${pace.tierLabel}"
                    }
            ) {
                drawRoundRect(
                    color = style.surface,
                    topLeft = Offset.Zero,
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                )
                if (frac > 0f) {
                    val barColor = when {
                        pace.isCapReached -> style.warn
                        pace.awardedXpToday >= pace.softCap -> style.ember
                        else -> style.ok
                    }
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset.Zero,
                        size = Size(size.width * frac, size.height),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                    )
                }
                val markerX = size.width * softMarkerFrac
                drawLine(
                    color = style.lineStrong,
                    start = Offset(markerX, 0f),
                    end = Offset(markerX, size.height),
                    strokeWidth = 2.dp.toPx()
                )
            }

            Text(
                text = "Coins today: ${pace.coinsToday}/${pace.coinCap} · Soft taper after ${pace.softCap} XP, hard cap ${pace.hardCap} XP (milestones exempt).",
                style = MaterialTheme.typography.labelSmall,
                color = style.text2
            )

            AnimatedVisibility(
                visible = showPaceSettings,
                enter = if (style.reducedMotion) EnterTransition.None else fadeIn() + expandVertically(),
                exit = if (style.reducedMotion) ExitTransition.None else fadeOut() + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = style.line)
                    Text("Daily soft / hard cap presets", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PACE_PRESETS.forEach { (label, soft, hard) ->
                            val isSelected = pace.softCap == soft && pace.hardCap == hard
                            CairnSelectChip(
                                label = "$label $soft/$hard",
                                selected = isSelected,
                                isEmberHighlight = true,
                                onClick = { viewModel.updateDailyXpCaps(soft, hard) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 3. Quick Rest-Day Shield Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CairnPrimaryButton(
                onClick = {
                    haptic.performIfEnabled(style.hapticsEnabled, HapticFeedbackType.LongPress)
                    viewModel.buyRestDayShield(15)
                },
                enabled = appState.coins >= 15,
                modifier = Modifier.weight(1f)
            ) {
                Icon(CairnIcons.ShieldCheck, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text("Buy Shield (15 🪙)", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (appState.restDayTokens > 0 && !shieldUsedToday) {
                CairnSecondaryButton(
                    onClick = {
                        haptic.performIfEnabled(style.hapticsEnabled)
                        viewModel.useRestDayToken()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(CairnIcons.Shield, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Shield Today", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        // 4. Category Filter Tabs + Create Reward CTA
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("CATALOG (${filteredRewards.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
            CairnSecondaryButton(
                onClick = {
                    editingReward = null
                    showEditorDialog = true
                },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("New Reward", style = MaterialTheme.typography.labelMedium)
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            REWARD_CATEGORIES.forEach { (catId, label) ->
                val isSelected = selectedCategory == catId
                Surface(
                    shape = RoundedCornerShape(style.smallCorner),
                    color = if (isSelected) style.primary else style.surfaceSunken,
                    border = BorderStroke(1.dp, if (isSelected) style.primary else style.line),
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(style.smallCorner))
                        .clickable { selectedCategory = catId }
                        .semantics {
                            role = Role.Tab
                            selected = isSelected
                        }
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) style.onPrimary else style.text2
                        )
                    }
                }
            }
        }

        // 5. Reward Items List
        if (filteredRewards.isEmpty()) {
            CairnSunkenBox {
                Text(
                    text = "No rewards in this category yet. Tap New Reward to craft a personal treat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                filteredRewards.forEach { rw ->
                    val cooldownHoursLeft = GamificationAndRewardEngine.cooldownRemainingHours(rw, nowMs)
                    val affordable = appState.coins >= rw.cost
                    val ready = cooldownHoursLeft == 0 && affordable
                    val catLabel = (rw.category ?: "treat").replaceFirstChar { it.uppercase() }

                    CairnSunkenBox(
                        borderColor = if (ready && rw.effectKey == "rest_shield") style.ember.copy(alpha = 0.35f) else style.line
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Row(
                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(style.smallCorner),
                                    color = style.surface,
                                    border = BorderStroke(1.dp, style.line),
                                    tonalElevation = 0.dp,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = CairnIcons.forEmojiOrKey(rw.icon),
                                            contentDescription = null,
                                            tint = style.emberText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = rw.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text
                                    )
                                    if (!rw.description.isNullOrBlank()) {
                                        Text(
                                            text = rw.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = style.text2
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CairnTagBadge(text = catLabel, isEmber = rw.effectKey == "rest_shield")
                                        Text(
                                            text = "Redeemed ${rw.redeemedCount ?: 0}x",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                            color = style.text2
                                        )
                                        if (cooldownHoursLeft > 0) {
                                            Text(
                                                text = "Ready in ${cooldownHoursLeft}h",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                                color = style.warn
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(style.smallCorner))
                                        .clickable(role = Role.Button) {
                                            editingReward = rw
                                            showEditorDialog = true
                                        }
                                        .semantics { contentDescription = "Edit ${rw.title}" },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(CairnIcons.Edit3, contentDescription = null, tint = style.text2, modifier = Modifier.size(16.dp))
                                }
                                if (confirmDeleteRewardId == rw.id) {
                                    CairnSecondaryButton(
                                        onClick = {
                                            viewModel.deleteReward(rw.id)
                                            confirmDeleteRewardId = null
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text("Confirm", style = MaterialTheme.typography.labelSmall, color = style.danger)
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(style.smallCorner))
                                            .clickable(role = Role.Button) { confirmDeleteRewardId = rw.id }
                                            .semantics { contentDescription = "Delete ${rw.title}" },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(CairnIcons.Trash2, contentDescription = null, tint = style.text2, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            CairnPrimaryButton(
                                onClick = {
                                    haptic.performIfEnabled(style.hapticsEnabled, HapticFeedbackType.LongPress)
                                    viewModel.redeemReward(rw.id)
                                },
                                enabled = ready,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(CairnIcons.Coins, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                val buttonLabel = when {
                                    cooldownHoursLeft > 0 -> "Cooling down (${cooldownHoursLeft}h)"
                                    !affordable -> "Need ${rw.cost - appState.coins} more · ${rw.cost} coins"
                                    else -> "Redeem (${rw.cost} coins)"
                                }
                                Text(buttonLabel, style = MaterialTheme.typography.labelMedium, fontFamily = CairnMonoFamily)
                            }
                        }
                    }
                }
            }
        }

        // 6. Collapsible Redemption History
        CairnSunkenBox(contentPadding = PaddingValues(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(style.smallCorner))
                    .clickable(role = Role.Button) { showHistory = !showHistory },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "REDEMPTION HISTORY (${history.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text2
                )
                Icon(
                    imageVector = if (showHistory) CairnIcons.ChevronUp else CairnIcons.ChevronDown,
                    contentDescription = if (showHistory) "Hide redemption history" else "Show redemption history",
                    tint = style.text2,
                    modifier = Modifier.size(16.dp)
                )
            }
            AnimatedVisibility(
                visible = showHistory,
                enter = if (style.reducedMotion) EnterTransition.None else fadeIn() + expandVertically(),
                exit = if (style.reducedMotion) ExitTransition.None else fadeOut() + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HorizontalDivider(color = style.line)
                    if (history.isEmpty()) {
                        Text(
                            text = "No rewards redeemed yet. Earn coins through balanced habits, workouts, focus blocks, and reflections.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    } else {
                        history.take(12).forEach { entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = style.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${entry.dateStr} · ${entry.category.replaceFirstChar { it.uppercase() }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = style.text2
                                    )
                                }
                                Text(
                                    text = "-${entry.cost} 🪙",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.emberText
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditorDialog) {
        RewardEditorDialog(
            initial = editingReward,
            onDismiss = {
                showEditorDialog = false
                editingReward = null
            },
            onSave = { title, cost, icon, description, category, cooldown ->
                viewModel.saveCustomReward(
                    id = editingReward?.id,
                    title = title,
                    cost = cost,
                    icon = icon,
                    description = description,
                    category = category,
                    cooldownHours = cooldown
                )
                showEditorDialog = false
                editingReward = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RewardEditorDialog(
    initial: RewardItem?,
    onDismiss: () -> Unit,
    onSave: (title: String, cost: Int, icon: String, description: String?, category: String, cooldownHours: Int) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var title by rememberSaveable(initial?.id) { mutableStateOf(initial?.title ?: "") }
    var costText by rememberSaveable(initial?.id) { mutableStateOf((initial?.cost ?: 10).toString()) }
    var description by rememberSaveable(initial?.id) { mutableStateOf(initial?.description ?: "") }
    var selectedIcon by rememberSaveable(initial?.id) { mutableStateOf(initial?.icon ?: "☕") }
    var selectedCategory by rememberSaveable(initial?.id) { mutableStateOf(initial?.category ?: "treat") }
    var selectedCooldown by rememberSaveable(initial?.id) { mutableIntStateOf(initial?.cooldownHours ?: 24) }
    var titleError by rememberSaveable(initial?.id) { mutableStateOf<String?>(null) }
    var costError by rememberSaveable(initial?.id) { mutableStateOf<String?>(null) }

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
                    text = if (initial != null) "Edit Reward" else "Create Custom Reward",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        titleError = null
                    },
                    label = { Text("Reward Title") },
                    isError = titleError != null,
                    supportingText = titleError?.let { msg -> { Text(msg, color = style.danger) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = costText,
                    onValueChange = {
                        costText = it.filter(Char::isDigit).take(3)
                        costError = null
                    },
                    label = { Text("Coin Cost (1–999)") },
                    isError = costError != null,
                    supportingText = costError?.let { msg -> { Text(msg, color = style.danger) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Category", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    REWARD_CATEGORIES.filter { it.first != "all" }.forEach { (catId, label) ->
                        CairnSelectChip(
                            label = label,
                            selected = selectedCategory == catId,
                            isEmberHighlight = true,
                            onClick = { selectedCategory = catId }
                        )
                    }
                }

                Text("Icon marker", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    REWARD_ICON_OPTIONS.forEach { (emoji, label) ->
                        val active = selectedIcon == emoji
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(style.smallCorner))
                                .clickable { selectedIcon = emoji }
                                .semantics { contentDescription = label },
                            shape = RoundedCornerShape(style.smallCorner),
                            color = if (active) style.emberSoft else style.surfaceSunken,
                            border = BorderStroke(1.dp, if (active) style.ember else style.line),
                            tonalElevation = 0.dp
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = CairnIcons.forEmojiOrKey(emoji),
                                    contentDescription = null,
                                    tint = if (active) style.emberText else style.text2,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Text("Cooldown", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    COOLDOWN_PRESETS.forEach { (hrs, label) ->
                        CairnSelectChip(
                            label = label,
                            selected = selectedCooldown == hrs,
                            onClick = { selectedCooldown = hrs }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CairnSecondaryButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) { Text("Cancel") }
                    CairnPrimaryButton(
                        onClick = {
                            val cleanTitle = title.trim()
                            val parsedCost = costText.toIntOrNull()
                            var valid = true
                            if (cleanTitle.isEmpty()) {
                                titleError = "Enter a reward title"
                                valid = false
                            }
                            if (parsedCost == null || parsedCost < 1 || parsedCost > 999) {
                                costError = "Enter coins between 1 and 999"
                                valid = false
                            }
                            if (valid && parsedCost != null) {
                                onSave(
                                    cleanTitle,
                                    parsedCost,
                                    selectedIcon,
                                    description.trim().ifBlank { null },
                                    selectedCategory,
                                    selectedCooldown
                                )
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text(if (initial != null) "Save" else "Create") }
                }
            }
        }
    }
}
