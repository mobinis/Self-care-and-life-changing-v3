package com.selfcarehero.nativeapp.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
    onOpenCopilot: () -> Unit,
    onOpenBackupHub: () -> Unit,
    onLockApp: () -> Unit,
    onOpenLifeToolkit: () -> Unit = {},
    onOpenLifeConstellation: () -> Unit = {},
    onOpenPocketWinsJar: () -> Unit = {},
    onOpenThoughtReframe: () -> Unit = {},
    onOpenEveningShutdown: () -> Unit = {}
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

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 900.dp)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            border = BorderStroke(1.dp, style.line)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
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
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeaderSquareButton(
                            icon = CairnIcons.ChevronLeft,
                            contentDescription = backButtonLabel,
                            onClick = {
                                haptic.performIfEnabled(style.hapticsEnabled)
                                onBack()
                            }
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .semantics(mergeDescendants = true) { heading() }
                        ) {
                            Text(
                                text = screenMeta.title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Medium,
                                color = style.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = screenMeta.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Preview HeaderBar utility cluster: Shield (MVD) | Bell (Badge) | Sun/Moon | MoreHorizontal
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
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
                                    .offset(x = (-2).dp, y = 2.dp)
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(style.ember),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (activeReminderCount > 9) "9+" else "$activeReminderCount",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.onEmber
                                )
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

                    Box(contentAlignment = Alignment.Center) {
                        HeaderSquareButton(
                            icon = CairnIcons.MoreHorizontal,
                            contentDescription = "More Options",
                            isActiveInk = moreExpanded,
                            onClick = {
                                haptic.performIfEnabled(style.hapticsEnabled)
                                moreExpanded = !moreExpanded
                            }
                        )
                        DropdownMenu(
                            expanded = moreExpanded,
                            onDismissRequest = { moreExpanded = false },
                            containerColor = style.surfaceRaised
                        ) {
                            Text(
                                text = "Tools & Settings",
                                style = MaterialTheme.typography.labelMedium,
                                color = style.text2,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                            HorizontalDivider(color = style.line)
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(CairnIcons.Settings, contentDescription = null, tint = style.text2, modifier = Modifier.size(18.dp))
                                },
                                text = {
                                    Column {
                                        Text("Settings & Controls", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = style.text)
                                        Text("Appearance, backups & defaults", style = MaterialTheme.typography.bodySmall, color = style.text2)
                                    }
                                },
                                onClick = {
                                    moreExpanded = false
                                    onOpenSettings()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        CairnIcons.Shield,
                                        contentDescription = null,
                                        tint = if (lowEnergyOrMvdOn) style.emberText else style.text2,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                text = {
                                    Column {
                                        Text(
                                            if (lowEnergyOrMvdOn) "Exit Low-Energy / MVD" else "Low-Energy / MVD Mode",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = style.text
                                        )
                                        Text("Essential items & smaller daily actions", style = MaterialTheme.typography.bodySmall, color = style.text2)
                                    }
                                },
                                onClick = {
                                    moreExpanded = false
                                    onToggleLowEnergyMvd()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(CairnIcons.Compass, contentDescription = null, tint = style.catMind, modifier = Modifier.size(18.dp))
                                },
                                text = {
                                    Column {
                                        Text("Life Toolkit", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = style.text)
                                        Text("Brain dump, 2×2 sort, resets & decisions", style = MaterialTheme.typography.bodySmall, color = style.text2)
                                    }
                                },
                                onClick = {
                                    moreExpanded = false
                                    onOpenLifeToolkit()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(CairnIcons.Share2, contentDescription = null, tint = style.categoryPalette("relationships").main, modifier = Modifier.size(18.dp))
                                },
                                text = {
                                    Column {
                                        Text("Living Life Web", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = style.text)
                                        Text("See how people, habits & systems connect", style = MaterialTheme.typography.bodySmall, color = style.text2)
                                    }
                                },
                                onClick = {
                                    moreExpanded = false
                                    onOpenLifeConstellation()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(CairnIcons.Sparkles, contentDescription = null, tint = style.categoryPalette("joy").main, modifier = Modifier.size(18.dp))
                                },
                                text = {
                                    Column {
                                        Text("Pocket Wins Jar", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = style.text)
                                        Text("Pull a real win or drop a kind note", style = MaterialTheme.typography.bodySmall, color = style.text2)
                                    }
                                },
                                onClick = {
                                    moreExpanded = false
                                    onOpenPocketWinsJar()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(CairnIcons.Brain, contentDescription = null, tint = style.categoryPalette("learning").main, modifier = Modifier.size(18.dp))
                                },
                                text = {
                                    Column {
                                        Text("Thought Reframe", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = style.text)
                                        Text("Soften harsh thoughts into calm clarity", style = MaterialTheme.typography.bodySmall, color = style.text2)
                                    }
                                },
                                onClick = {
                                    moreExpanded = false
                                    onOpenThoughtReframe()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(CairnIcons.Moon, contentDescription = null, tint = style.categoryPalette("rest").main, modifier = Modifier.size(18.dp))
                                },
                                text = {
                                    Column {
                                        Text("Evening Closure", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = style.text)
                                        Text("Park open loops & rest with gratitude", style = MaterialTheme.typography.bodySmall, color = style.text2)
                                    }
                                },
                                onClick = {
                                    moreExpanded = false
                                    onOpenEveningShutdown()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(CairnIcons.Wind, contentDescription = null, tint = style.text2, modifier = Modifier.size(18.dp))
                                },
                                text = {
                                    Column {
                                        Text("Breath Pacer (4-4-4-4)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = style.text)
                                        Text("Guided breathing reset", style = MaterialTheme.typography.bodySmall, color = style.text2)
                                    }
                                },
                                onClick = {
                                    moreExpanded = false
                                    onOpenBreathPacer()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(CairnIcons.Bot, contentDescription = null, tint = style.emberText, modifier = Modifier.size(18.dp))
                                },
                                text = {
                                    Column {
                                        Text("AI Co-Pilot & Agents", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = style.text)
                                        Text("Gemini bot · Freefall · OpenSky · Spacedive", style = MaterialTheme.typography.bodySmall, color = style.text2)
                                    }
                                },
                                onClick = {
                                    moreExpanded = false
                                    onOpenCopilot()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(CairnIcons.Smartphone, contentDescription = null, tint = style.text2, modifier = Modifier.size(18.dp))
                                },
                                text = {
                                    Column {
                                        Text("Export & Backups", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = style.text)
                                        Text("Encrypted .scb & JSON archive", style = MaterialTheme.typography.bodySmall, color = style.text2)
                                    }
                                },
                                onClick = {
                                    moreExpanded = false
                                    onOpenBackupHub()
                                }
                            )
                            if (appState.pinLockEnabled) {
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(CairnIcons.Lock, contentDescription = null, tint = style.danger, modifier = Modifier.size(18.dp))
                                    },
                                    text = {
                                        Text("Lock App Now", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = style.danger)
                                    },
                                    onClick = {
                                        moreExpanded = false
                                        onLockApp()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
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
    onSelectRoute: (SanctuaryRoute) -> Unit,
    onOpenSpeedDial: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val haptic = LocalHapticFeedback.current
    val activeNavGroup = remember(currentRoute) {
        TodayNavigationEngine.resolveBottomNavGroup(currentRoute.route)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = style.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 1.dp, color = style.line)
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 900.dp)
                        .navigationBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    BottomNavTabItem(
                        label = "Home",
                        icon = CairnIcons.CalendarCheck,
                        selected = activeNavGroup == BottomNavGroupId.TODAY,
                        onClick = {
                            haptic.performIfEnabled(style.hapticsEnabled)
                            onSelectRoute(SanctuaryRoute.TODAY)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    BottomNavTabItem(
                        label = "Time Block",
                        icon = CairnIcons.Clock,
                        selected = activeNavGroup == BottomNavGroupId.TIME_BLOCK,
                        onClick = {
                            haptic.performIfEnabled(style.hapticsEnabled)
                            onSelectRoute(SanctuaryRoute.TIME_BLOCK)
                        },
                        modifier = Modifier.weight(1f)
                    )

                    // Center Flat Ink Quick Action (+) matching Preview BottomNav
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .offset(y = (-6).dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            modifier = Modifier.size(56.dp),
                            shape = CircleShape,
                            color = style.surface,
                            border = BorderStroke(2.dp, style.surface),
                            tonalElevation = 0.dp
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(1.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                FloatingActionButton(
                                    onClick = {
                                        haptic.performIfEnabled(style.hapticsEnabled, HapticFeedbackType.LongPress)
                                        onOpenSpeedDial()
                                    },
                                    shape = CircleShape,
                                    containerColor = style.primary,
                                    contentColor = style.onPrimary,
                                    elevation = FloatingActionButtonDefaults.elevation(
                                        defaultElevation = 0.dp,
                                        pressedElevation = 0.dp,
                                        hoveredElevation = 0.dp,
                                        focusedElevation = 0.dp
                                    ),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .semantics {
                                            contentDescription = "Quick Action Speed Dial"
                                            role = Role.Button
                                        }
                                ) {
                                    Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(22.dp))
                                }
                            }
                        }
                    }

                    BottomNavTabItem(
                        label = "Systems",
                        icon = CairnIcons.Sprout,
                        selected = activeNavGroup == BottomNavGroupId.GROWTH,
                        onClick = {
                            haptic.performIfEnabled(style.hapticsEnabled)
                            onSelectRoute(SanctuaryRoute.GROWTH)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    BottomNavTabItem(
                        label = "Insights",
                        icon = CairnIcons.BarChart3,
                        selected = activeNavGroup == BottomNavGroupId.INSIGHTS,
                        onClick = {
                            haptic.performIfEnabled(style.hapticsEnabled)
                            onSelectRoute(SanctuaryRoute.INSIGHTS)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomNavTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val iconTint = if (selected) style.ember else style.text2
    val labelTint = if (selected) style.emberText else style.text2
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(style.controlCorner))
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics(mergeDescendants = true) {
                role = Role.Tab
                this.selected = selected
                contentDescription = label
                if (selected) {
                    stateDescription = "Selected"
                }
            }
            .padding(vertical = 4.dp, horizontal = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(width = 20.dp, height = 2.dp)
                    .clip(CircleShape)
                    .background(style.ember)
            )
        }
        Column(
            modifier = Modifier.padding(top = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                color = labelTint,
                maxLines = 1,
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
    AnimatedVisibility(visible = !message.isNullOrBlank(), modifier = modifier) {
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

