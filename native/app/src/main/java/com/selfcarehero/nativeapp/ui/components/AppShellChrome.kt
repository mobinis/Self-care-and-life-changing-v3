package com.selfcarehero.nativeapp.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BottomNavGroupId
import com.selfcarehero.nativeapp.domain.TodayNavigationEngine
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.theme.performIfEnabled

@Composable
fun SanctuaryHeaderBar(
    appState: AppState,
    currentRoute: SanctuaryRoute,
    selectedGrowthHub: GrowthHub,
    isDarkMode: Boolean,
    activeReminderCount: Int,
    backButtonLabel: String,
    onBack: () -> Unit,
    onToggleLowEnergyMvd: () -> Unit,
    onOpenReminders: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenBreathPacer: () -> Unit,
    onOpenBackupHub: () -> Unit,
    onLockApp: () -> Unit,
    onOpenLifeToolkit: () -> Unit = {},
    onOpenLifeConstellation: () -> Unit = {},
    onOpenPocketWinsJar: () -> Unit = {},
    onOpenThoughtReframe: () -> Unit = {},
    onOpenEveningShutdown: () -> Unit = {},
    onOpenInsights: () -> Unit = {},
    onOpenGlobalSearch: () -> Unit = {},
    onOpenReportProblem: () -> Unit = {}
) {
    val style = LocalSanctuaryStyle.current
    val haptic = LocalHapticFeedback.current
    val lowEnergyOrMvdOn = appState.mvdModeEnabled == true || appState.lowEnergyMode
    var moreExpanded by remember { mutableStateOf(false) }

    val screenMeta = remember(currentRoute, selectedGrowthHub) {
        TodayNavigationEngine.resolveRouteMeta(
            routeId = currentRoute.route,
            growthHubId = if (currentRoute == SanctuaryRoute.GROWTH) selectedGrowthHub.id else null
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(style.bg)
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 900.dp)
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            val isCompactHeader = maxWidth < 380.dp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (currentRoute == SanctuaryRoute.TODAY) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .semantics(mergeDescendants = true) { heading() },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CairnLogoMark(size = 24.dp, description = null)
                        Text(
                            text = screenMeta.title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = style.displayFontFamily
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = style.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    val routeCategory = remember(currentRoute, selectedGrowthHub) {
                        when (currentRoute) {
                            SanctuaryRoute.PLAN -> "systems"
                            SanctuaryRoute.TIME_BLOCK -> "deep-work"
                            SanctuaryRoute.LEARN -> "learning"
                            SanctuaryRoute.VAULT -> "learning"
                            SanctuaryRoute.YOU -> "systems"
                            SanctuaryRoute.GROWTH -> when (selectedGrowthHub) {
                                GrowthHub.BODY -> "health"
                                GrowthHub.LIBRARY, GrowthHub.THINGS_LEARNED, GrowthHub.RECALL, GrowthHub.MINDMAP, GrowthHub.EXPLORATION -> "learning"
                                GrowthHub.VIRTUES -> "relationships"
                                GrowthHub.STUDIO -> "rest"
                                GrowthHub.ROADMAP, GrowthHub.LAB, GrowthHub.COMPOUNDING, GrowthHub.LIFE_ATLAS -> "deep-work"
                                GrowthHub.DOMAINS, GrowthHub.SYSTEMS -> "systems"
                            }
                            SanctuaryRoute.REFLECT -> "rest"
                            SanctuaryRoute.INSIGHTS -> "learning"
                            SanctuaryRoute.REMINDERS -> "joy"
                            SanctuaryRoute.URGE -> "health"
                            SanctuaryRoute.SETTINGS, SanctuaryRoute.PLUGINS, SanctuaryRoute.PLUGIN_DETAIL, SanctuaryRoute.PLUGIN_EDITOR -> "systems"
                            SanctuaryRoute.TODAY -> "systems"
                        }
                    }
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HeaderSquareButton(
                            icon = CairnIcons.ChevronLeft,
                            contentDescription = backButtonLabel,
                            onClick = {
                                haptic.performIfEnabled(style.hapticsEnabled)
                                onBack()
                            }
                        )
                        CategoryIconTile(category = routeCategory, size = CategoryTileSize.SM)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .semantics(mergeDescendants = true) { heading() }
                        ) {
                            Text(
                                text = screenMeta.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = style.displayFontFamily),
                                fontWeight = FontWeight.SemiBold,
                                color = style.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = screenMeta.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // HeaderBar utility cluster: Shield (MVD) | Bell (Badge) | Sun/Moon | MoreHorizontal
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (!isCompactHeader) {
                        HeaderSquareButton(
                            icon = CairnIcons.Shield,
                            contentDescription = if (lowEnergyOrMvdOn) {
                                "Minimum Viable Day active, tap to restore full view"
                            } else {
                                "Switch to Minimum Viable Day"
                            },
                            isActiveEmber = lowEnergyOrMvdOn,
                            onClick = {
                                haptic.performIfEnabled(style.hapticsEnabled)
                                onToggleLowEnergyMvd()
                            }
                        )

                        Box(contentAlignment = Alignment.Center) {
                            HeaderSquareButton(
                                icon = CairnIcons.Bell,
                                contentDescription = if (activeReminderCount > 0) {
                                    "Notifications ($activeReminderCount active)"
                                } else {
                                    "Notifications"
                                },
                                isActiveEmber = currentRoute == SanctuaryRoute.REMINDERS,
                                onClick = {
                                    haptic.performIfEnabled(style.hapticsEnabled)
                                    onOpenReminders()
                                }
                            )
                            if (activeReminderCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = (-1).dp, y = 1.dp)
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(style.ember),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (activeReminderCount > 9) "9+" else "$activeReminderCount",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.onEmber
                                    )
                                }
                            }
                        }
                    }

                    HeaderSquareButton(
                        icon = if (isDarkMode) CairnIcons.Sun else CairnIcons.Moon,
                        contentDescription = if (isDarkMode) "Switch to Light Mode" else "Switch to Dark Mode",
                        tint = style.text,
                        onClick = {
                            haptic.performIfEnabled(style.hapticsEnabled)
                            onToggleTheme()
                        }
                    )

                    HeaderSquareButton(
                        icon = CairnIcons.MoreHorizontal,
                        contentDescription = "More Options",
                        isActiveInk = moreExpanded,
                        onClick = {
                            haptic.performIfEnabled(style.hapticsEnabled)
                            moreExpanded = !moreExpanded
                        }
                    )
                }
            }
        }
        val isPrimaryShellDestination = currentRoute in setOf(
            SanctuaryRoute.TODAY,
            SanctuaryRoute.PLAN,
            SanctuaryRoute.LEARN,
            SanctuaryRoute.VAULT,
            SanctuaryRoute.YOU
        )
        if (isPrimaryShellDestination) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 900.dp)
                    .padding(start = 12.dp, end = 12.dp, bottom = 6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(style.controlCorner),
                    color = style.surfaceSunken,
                    border = BorderStroke(1.dp, style.line),
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(style.controlCorner))
                        .clickable(role = Role.Button) {
                            haptic.performIfEnabled(style.hapticsEnabled)
                            onOpenGlobalSearch()
                        }
                        .semantics {
                            role = Role.Button
                            contentDescription = "Global Search"
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = CairnIcons.Search,
                            contentDescription = null,
                            tint = style.text2,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Search tasks, goals, lessons, notes…",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        CairnTagBadge(text = "Search")
                    }
                }
            }
        }
        CairnEditorialDivider()
    }

    if (moreExpanded) {
        SanctuaryMoreMenuSheet(
            lowEnergyOrMvdOn = lowEnergyOrMvdOn,
            pinLockEnabled = appState.pinLockEnabled,
            onDismiss = { moreExpanded = false },
            onOpenGlobalSearch = {
                moreExpanded = false
                onOpenGlobalSearch()
            },
            onToggleLowEnergyMvd = {
                moreExpanded = false
                onToggleLowEnergyMvd()
            },
            onOpenBreathPacer = {
                moreExpanded = false
                onOpenBreathPacer()
            },
            onOpenPocketWinsJar = {
                moreExpanded = false
                onOpenPocketWinsJar()
            },
            onOpenThoughtReframe = {
                moreExpanded = false
                onOpenThoughtReframe()
            },
            onOpenLifeToolkit = {
                moreExpanded = false
                onOpenLifeToolkit()
            },
            onOpenEveningShutdown = {
                moreExpanded = false
                onOpenEveningShutdown()
            },
            onOpenLifeConstellation = {
                moreExpanded = false
                onOpenLifeConstellation()
            },
            onOpenInsights = {
                moreExpanded = false
                onOpenInsights()
            },
            onOpenSettings = {
                moreExpanded = false
                onOpenSettings()
            },
            onOpenReminders = {
                moreExpanded = false
                onOpenReminders()
            },
            activeReminderCount = activeReminderCount,
            onOpenBackupHub = {
                moreExpanded = false
                onOpenBackupHub()
            },
            onOpenReportProblem = {
                moreExpanded = false
                onOpenReportProblem()
            },
            onLockApp = {
                moreExpanded = false
                onLockApp()
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SanctuaryMoreMenuSheet(
    lowEnergyOrMvdOn: Boolean,
    pinLockEnabled: Boolean,
    onDismiss: () -> Unit,
    onOpenGlobalSearch: () -> Unit,
    onToggleLowEnergyMvd: () -> Unit,
    onOpenBreathPacer: () -> Unit,
    onOpenPocketWinsJar: () -> Unit,
    onOpenThoughtReframe: () -> Unit,
    onOpenLifeToolkit: () -> Unit,
    onOpenEveningShutdown: () -> Unit,
    onOpenLifeConstellation: () -> Unit,
    onOpenInsights: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenReminders: () -> Unit,
    activeReminderCount: Int,
    onOpenBackupHub: () -> Unit,
    onOpenReportProblem: () -> Unit,
    onLockApp: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val joyPal = style.categoryPalette("joy")
    val learnPal = style.categoryPalette("learning")
    val restPal = style.categoryPalette("rest")
    val carePal = style.categoryPalette("relationships")
    val mindPal = style.categoryPalette("systems")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = style.surface,
        contentColor = style.text,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        tonalElevation = 0.dp,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(style.lineStrong)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tools & Settings",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        text = "Quick resets, reflection & app controls",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(style.controlCorner))
                        .clickable(role = Role.Button, onClick = onDismiss)
                        .semantics { contentDescription = "Close tools menu" },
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

            // Section 1: Quick Resets (2x2 cute color-coded square tiles)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Quick resets",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text2,
                    modifier = Modifier
                        .padding(horizontal = 2.dp)
                        .semantics { heading() }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MoreMenuQuickTile(
                        title = if (lowEnergyOrMvdOn) "Low-Energy On" else "Low-Energy Mode",
                        subtitle = if (lowEnergyOrMvdOn) "Tap for full day" else "Essentials only",
                        icon = CairnIcons.Shield,
                        tileBg = if (lowEnergyOrMvdOn) style.emberSoft else style.surfaceSunken,
                        tileBorder = if (lowEnergyOrMvdOn) style.ember else style.line,
                        iconTint = if (lowEnergyOrMvdOn) style.emberText else style.text,
                        iconBg = style.surface,
                        onClick = {
                            haptic.performIfEnabled(style.hapticsEnabled)
                            onToggleLowEnergyMvd()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    MoreMenuQuickTile(
                        title = "Breath Pacer",
                        subtitle = "4-4-4-4 reset",
                        icon = CairnIcons.Wind,
                        tileBg = restPal.soft,
                        tileBorder = restPal.border,
                        iconTint = restPal.main,
                        iconBg = style.surface,
                        onClick = {
                            haptic.performIfEnabled(style.hapticsEnabled)
                            onOpenBreathPacer()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MoreMenuQuickTile(
                        title = "Pocket Wins",
                        subtitle = "Pull a kind note",
                        icon = CairnIcons.Sparkles,
                        tileBg = joyPal.soft,
                        tileBorder = joyPal.border,
                        iconTint = joyPal.main,
                        iconBg = style.surface,
                        onClick = {
                            haptic.performIfEnabled(style.hapticsEnabled)
                            onOpenPocketWinsJar()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    MoreMenuQuickTile(
                        title = "Thought Reframe",
                        subtitle = "Calm perspective",
                        icon = CairnIcons.Brain,
                        tileBg = learnPal.soft,
                        tileBorder = learnPal.border,
                        iconTint = learnPal.main,
                        iconBg = style.surface,
                        onClick = {
                            haptic.performIfEnabled(style.hapticsEnabled)
                            onOpenThoughtReframe()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Section 2: Mind & Reflection
            MoreMenuGroupCard(title = "Mind & reflection") {
                MoreMenuRowItem(
                    title = "Life Toolkit",
                    subtitle = "Brain dump, 2×2 sort, resets & decisions",
                    icon = CairnIcons.Compass,
                    iconBg = mindPal.soft,
                    iconBorder = mindPal.border,
                    iconTint = mindPal.main,
                    onClick = {
                        haptic.performIfEnabled(style.hapticsEnabled)
                        onOpenLifeToolkit()
                    }
                )
                HorizontalDivider(color = style.line, modifier = Modifier.padding(start = 60.dp))
                MoreMenuRowItem(
                    title = "Evening Closure",
                    subtitle = "Park open loops & rest with gratitude",
                    icon = CairnIcons.Moon,
                    iconBg = restPal.soft,
                    iconBorder = restPal.border,
                    iconTint = restPal.main,
                    onClick = {
                        haptic.performIfEnabled(style.hapticsEnabled)
                        onOpenEveningShutdown()
                    }
                )
                HorizontalDivider(color = style.line, modifier = Modifier.padding(start = 60.dp))
                MoreMenuRowItem(
                    title = "Living Life Web",
                    subtitle = "How people, habits & systems connect",
                    icon = CairnIcons.Share2,
                    iconBg = carePal.soft,
                    iconBorder = carePal.border,
                    iconTint = carePal.main,
                    onClick = {
                        haptic.performIfEnabled(style.hapticsEnabled)
                        onOpenLifeConstellation()
                    }
                )
                HorizontalDivider(color = style.line, modifier = Modifier.padding(start = 60.dp))
                MoreMenuRowItem(
                    title = "Insights & Analytics",
                    subtitle = "Trends, consistency & progress patterns",
                    icon = CairnIcons.BarChart3,
                    iconBg = learnPal.soft,
                    iconBorder = learnPal.border,
                    iconTint = learnPal.main,
                    onClick = {
                        haptic.performIfEnabled(style.hapticsEnabled)
                        onOpenInsights()
                    }
                )
            }

            // Section 3: Search & Navigation
            MoreMenuGroupCard(title = "Search & workspace") {
                MoreMenuRowItem(
                    title = "Global Search",
                    subtitle = "Find tasks, goals, lessons, notes & resources",
                    icon = CairnIcons.Search,
                    iconBg = mindPal.soft,
                    iconBorder = mindPal.border,
                    iconTint = mindPal.main,
                    onClick = {
                        haptic.performIfEnabled(style.hapticsEnabled)
                        onOpenGlobalSearch()
                    }
                )
            }

            // Section 4: App & Safety
            MoreMenuGroupCard(title = "App & safety") {
                MoreMenuRowItem(
                    title = "Settings & Controls",
                    subtitle = "Themes, pace limits & defaults",
                    icon = CairnIcons.Settings,
                    iconBg = style.surfaceSunken,
                    iconBorder = style.line,
                    iconTint = style.text2,
                    onClick = {
                        haptic.performIfEnabled(style.hapticsEnabled)
                        onOpenSettings()
                    }
                )
                HorizontalDivider(color = style.line, modifier = Modifier.padding(start = 60.dp))
                MoreMenuRowItem(
                    title = if (activeReminderCount > 0) "Alarms & Reminders ($activeReminderCount)" else "Alarms & Reminders",
                    subtitle = "Schedules, quiet hours & reliability",
                    icon = CairnIcons.Bell,
                    iconBg = style.surfaceSunken,
                    iconBorder = style.line,
                    iconTint = style.text2,
                    onClick = {
                        haptic.performIfEnabled(style.hapticsEnabled)
                        onOpenReminders()
                    }
                )
                HorizontalDivider(color = style.line, modifier = Modifier.padding(start = 60.dp))
                MoreMenuRowItem(
                    title = "Export & Backups",
                    subtitle = "Encrypted .scb & JSON archive",
                    icon = CairnIcons.Smartphone,
                    iconBg = style.surfaceSunken,
                    iconBorder = style.line,
                    iconTint = style.text2,
                    onClick = {
                        haptic.performIfEnabled(style.hapticsEnabled)
                        onOpenBackupHub()
                    }
                )
                HorizontalDivider(color = style.line, modifier = Modifier.padding(start = 60.dp))
                MoreMenuRowItem(
                    title = "Report a Problem",
                    subtitle = "Redacted diagnostics & sanitized export",
                    icon = CairnIcons.AlertTriangle,
                    iconBg = style.warnSoft,
                    iconBorder = style.warn.copy(alpha = 0.4f),
                    iconTint = style.warn,
                    onClick = {
                        haptic.performIfEnabled(style.hapticsEnabled)
                        onOpenReportProblem()
                    }
                )
                if (pinLockEnabled) {
                    HorizontalDivider(color = style.line, modifier = Modifier.padding(start = 60.dp))
                    MoreMenuRowItem(
                        title = "Lock App Now",
                        subtitle = "Require PIN or biometric to re-enter",
                        icon = CairnIcons.Lock,
                        iconBg = style.dangerSoft,
                        iconBorder = style.danger.copy(alpha = 0.35f),
                        iconTint = style.danger,
                        titleColor = style.danger,
                        onClick = {
                            haptic.performIfEnabled(style.hapticsEnabled, HapticFeedbackType.LongPress)
                            onLockApp()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MoreMenuQuickTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tileBg: androidx.compose.ui.graphics.Color,
    tileBorder: androidx.compose.ui.graphics.Color,
    iconTint: androidx.compose.ui.graphics.Color,
    iconBg: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    Surface(
        modifier = modifier
            .heightIn(min = 76.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = tileBg,
        border = BorderStroke(1.dp, tileBorder),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(17.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MoreMenuGroupCard(
    title: String,
    content: @Composable () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = style.text2,
            modifier = Modifier
                .padding(horizontal = 2.dp)
                .semantics { heading() }
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = style.surfaceRaised,
            border = BorderStroke(1.dp, style.line),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun MoreMenuRowItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBg: androidx.compose.ui.graphics.Color,
    iconBorder: androidx.compose.ui.graphics.Color,
    iconTint: androidx.compose.ui.graphics.Color,
    titleColor: androidx.compose.ui.graphics.Color? = null,
    onClick: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            modifier = Modifier.size(36.dp),
            shape = RoundedCornerShape(10.dp),
            color = iconBg,
            border = BorderStroke(1.dp, iconBorder),
            tonalElevation = 0.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = titleColor ?: style.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = style.text2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = CairnIcons.ChevronRight,
            contentDescription = null,
            tint = style.text3,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun HeaderSquareButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    isActiveEmber: Boolean = false,
    isActiveInk: Boolean = false,
    tint: androidx.compose.ui.graphics.Color? = null
) {
    val style = LocalSanctuaryStyle.current
    val bg = when {
        isActiveEmber -> style.emberSoft
        isActiveInk -> style.primary
        else -> style.surfaceSunken
    }
    val bd = when {
        isActiveEmber -> style.ember
        isActiveInk -> style.primary
        else -> style.line
    }
    val fg = tint ?: when {
        isActiveEmber -> style.emberText
        isActiveInk -> style.onPrimary
        else -> style.text2
    }
    Surface(
        modifier = Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(style.controlCorner))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                role = Role.Button
                this.contentDescription = contentDescription
                if (isActiveEmber || isActiveInk) {
                    stateDescription = "Active"
                }
            },
        shape = RoundedCornerShape(style.controlCorner),
        color = bg,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, bd)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun SanctuaryBottomBar(
    currentRoute: SanctuaryRoute,
    selectedGrowthHub: GrowthHub? = null,
    onSelectRoute: (SanctuaryRoute) -> Unit,
    onOpenSpeedDial: () -> Unit = {}
) {
    val style = LocalSanctuaryStyle.current
    val haptic = LocalHapticFeedback.current
    val activeNavGroup = remember(currentRoute, selectedGrowthHub) {
        val hubId = if (currentRoute == SanctuaryRoute.GROWTH) selectedGrowthHub?.id else null
        TodayNavigationEngine.resolveBottomNavGroup(currentRoute.route, hubId)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = style.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            CairnEditorialDivider()
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 900.dp)
                        .navigationBarsPadding()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    BottomNavTabItem(
                        label = "Today",
                        icon = CairnIcons.CalendarCheck,
                        categoryKey = "deep-work",
                        selected = activeNavGroup == BottomNavGroupId.TODAY,
                        onClick = {
                            haptic.performIfEnabled(style.hapticsEnabled)
                            onSelectRoute(SanctuaryRoute.TODAY)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    BottomNavTabItem(
                        label = "Plan",
                        icon = CairnIcons.Clock,
                        categoryKey = "systems",
                        selected = activeNavGroup == BottomNavGroupId.PLAN,
                        onClick = {
                            haptic.performIfEnabled(style.hapticsEnabled)
                            onSelectRoute(SanctuaryRoute.PLAN)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    BottomNavTabItem(
                        label = "Learn",
                        icon = CairnIcons.BookOpen,
                        categoryKey = "learning",
                        selected = activeNavGroup == BottomNavGroupId.LEARN,
                        onClick = {
                            haptic.performIfEnabled(style.hapticsEnabled)
                            onSelectRoute(SanctuaryRoute.LEARN)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    BottomNavTabItem(
                        label = "Vault",
                        icon = CairnIcons.FolderOpen,
                        categoryKey = "learning",
                        selected = activeNavGroup == BottomNavGroupId.VAULT,
                        onClick = {
                            haptic.performIfEnabled(style.hapticsEnabled)
                            onSelectRoute(SanctuaryRoute.VAULT)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    BottomNavTabItem(
                        label = "You",
                        icon = CairnIcons.User,
                        categoryKey = "health",
                        selected = activeNavGroup == BottomNavGroupId.YOU,
                        onClick = {
                            haptic.performIfEnabled(style.hapticsEnabled)
                            onSelectRoute(SanctuaryRoute.YOU)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun SanctuaryQuickAddFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = modifier.windowInsetsPadding(
            WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal)
        ),
        contentAlignment = Alignment.Center
    ) {
        FloatingActionButton(
            onClick = {
                haptic.performIfEnabled(style.hapticsEnabled, HapticFeedbackType.LongPress)
                onClick()
            },
            containerColor = style.ember,
            contentColor = style.onEmber,
            shape = RoundedCornerShape(16.dp),
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 4.dp,
                pressedElevation = 6.dp
            ),
            modifier = Modifier
                .sizeIn(minWidth = 56.dp, minHeight = 56.dp)
                .semantics {
                    role = Role.Button
                    contentDescription = "Quick Add"
                }
        ) {
            Icon(
                imageVector = CairnIcons.Plus,
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun BottomNavTabItem(
    label: String,
    icon: ImageVector,
    categoryKey: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val pal = style.categoryPalette(categoryKey)
    val iconTint = if (selected) pal.main else style.text2
    val labelTint = if (selected) pal.ink else style.text2
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(style.controlCorner))
            .testTag("bottom_nav_${label.lowercase()}")
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics(mergeDescendants = true) {
                role = Role.Tab
                this.selected = selected
                contentDescription = label
                if (selected) {
                    stateDescription = "Selected"
                }
            }
            .padding(vertical = 3.dp, horizontal = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(top = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(style.smallCorner))
                    .background(if (selected) pal.soft else androidx.compose.ui.graphics.Color.Transparent)
                    .padding(horizontal = 10.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = labelTint,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun FloatingToastBanner(
    message: String?,
    modifier: Modifier = Modifier,
    canUndo: Boolean = false,
    onUndo: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null
) {
    val style = LocalSanctuaryStyle.current
    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        modifier = modifier,
        enter = if (style.reducedMotion) EnterTransition.None else fadeIn() + expandVertically(),
        exit = if (style.reducedMotion) ExitTransition.None else fadeOut() + shrinkVertically()
    ) {
        Surface(
            modifier = Modifier.semantics {
                liveRegion = LiveRegionMode.Polite
            },
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surfaceRaised,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            border = BorderStroke(1.dp, style.lineStrong)
        ) {
            Row(
                modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = message.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = style.text,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                if (canUndo && onUndo != null) {
                    Surface(
                        shape = RoundedCornerShape(style.controlCorner),
                        color = style.ember,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(style.controlCorner))
                            .clickable { onUndo() }
                            .semantics {
                                role = Role.Button
                                contentDescription = "Undo recent change"
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                CairnIcons.RefreshCw,
                                contentDescription = null,
                                tint = style.onEmber,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Undo",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = style.onEmber
                            )
                        }
                    }
                }

                if (onDismiss != null) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { onDismiss() }
                            .semantics {
                                role = Role.Button
                                contentDescription = "Dismiss notification"
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            CairnIcons.X,
                            contentDescription = null,
                            tint = style.text2,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

