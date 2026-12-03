package com.selfcarehero.nativeapp.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
    onLockApp: () -> Unit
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
                .padding(horizontal = 10.dp, vertical = 6.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (currentRoute == SanctuaryRoute.TODAY) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(40.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                CairnMark(
                                    size = 28.dp,
                                    emberTopStone = true,
                                    isDark = isDarkMode,
                                    description = "Cairn"
                                )
                            }
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .semantics(mergeDescendants = true) { heading() }
                        ) {
                            Text(
                                text = screenMeta.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = screenMeta.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(role = Role.Button) {
                                    haptic.performIfEnabled(style.hapticsEnabled)
                                    onBack()
                                }
                                .semantics {
                                    contentDescription = backButtonLabel
                                    role = Role.Button
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .semantics(mergeDescendants = true) { heading() }
                        ) {
                            Text(
                                text = screenMeta.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = screenMeta.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // Active MVD / Low-Energy quick status pill (taps cleanly to restore standard view)
                    if (lowEnergyOrMvdOn) {
                        Surface(
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(role = Role.Button) {
                                    haptic.performIfEnabled(style.hapticsEnabled)
                                    onToggleLowEnergyMvd()
                                }
                                .semantics {
                                    contentDescription = "Low-Energy and Minimum Viable Day active. Tap to restore standard view"
                                    stateDescription = "Active"
                                    role = Role.Button
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Default.Shield,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = "MVD",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }

                    // Reminder Bell
                    Box(contentAlignment = Alignment.Center) {
                        IconButton(
                            onClick = {
                                haptic.performIfEnabled(style.hapticsEnabled)
                                onOpenReminders()
                            },
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .semantics {
                                    contentDescription = if (activeReminderCount > 0) {
                                        "Alarms and Reminders, $activeReminderCount active"
                                    } else {
                                        "Alarms and Reminders"
                                    }
                                    role = Role.Button
                                }
                        ) {
                            Icon(
                                Icons.Default.Notifications,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = if (currentRoute == SanctuaryRoute.REMINDERS) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        if (activeReminderCount > 0) {
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-4).dp, y = 4.dp)
                                    .size(16.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondary
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (activeReminderCount > 9) "9+" else "$activeReminderCount",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondary
                                    )
                                }
                            }
                        }
                    }

                    // Theme toggle
                    IconButton(
                        onClick = {
                            haptic.performIfEnabled(style.hapticsEnabled)
                            onToggleTheme()
                        },
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .semantics {
                                contentDescription = if (isDarkMode) "Switch to light theme" else "Switch to dark theme"
                                role = Role.Button
                            }
                    ) {
                        Icon(
                            imageVector = if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = if (isDarkMode) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                        )
                    }

                    // Overflow More Utilities Menu (unified single Low-Energy / MVD control)
                    Box(contentAlignment = Alignment.Center) {
                        IconButton(
                            onClick = { moreExpanded = true },
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .semantics {
                                    contentDescription = "More utilities and settings menu"
                                    role = Role.Button
                                }
                        ) {
                            Icon(
                                Icons.Default.MoreHoriz,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = moreExpanded,
                            onDismissRequest = { moreExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (lowEnergyOrMvdOn) {
                                            "Exit Low-Energy / MVD Mode"
                                        } else {
                                            "Enable Low-Energy / MVD Mode"
                                        }
                                    )
                                },
                                onClick = {
                                    moreExpanded = false
                                    onToggleLowEnergyMvd()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Breath Pacer (4-4-4-4)") },
                                onClick = {
                                    moreExpanded = false
                                    onOpenBreathPacer()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Offline Copilot") },
                                onClick = {
                                    moreExpanded = false
                                    onOpenCopilot()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Export & Backup Hub") },
                                onClick = {
                                    moreExpanded = false
                                    onOpenBackupHub()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Settings & Themes") },
                                onClick = {
                                    moreExpanded = false
                                    onOpenSettings()
                                }
                            )
                            if (appState.pinLockEnabled) {
                                DropdownMenuItem(
                                    text = { Text("Lock App Now") },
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
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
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
                    icon = Icons.Default.CalendarToday,
                    selected = activeNavGroup == BottomNavGroupId.TODAY,
                    onClick = {
                        haptic.performIfEnabled(style.hapticsEnabled)
                        onSelectRoute(SanctuaryRoute.TODAY)
                    },
                    modifier = Modifier.weight(1f)
                )
                BottomNavTabItem(
                    label = "Time Block",
                    icon = Icons.Default.Schedule,
                    selected = activeNavGroup == BottomNavGroupId.TIME_BLOCK,
                    onClick = {
                        haptic.performIfEnabled(style.hapticsEnabled)
                        onSelectRoute(SanctuaryRoute.TIME_BLOCK)
                    },
                    modifier = Modifier.weight(1f)
                )

                // Center Floating Action Speed Dial (+)
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    FloatingActionButton(
                        onClick = {
                            haptic.performIfEnabled(style.hapticsEnabled, HapticFeedbackType.LongPress)
                            onOpenSpeedDial()
                        },
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
                        modifier = Modifier
                            .size(52.dp)
                            .semantics {
                                contentDescription = "Open Quick Actions"
                                role = Role.Button
                            }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(26.dp))
                    }
                }

                BottomNavTabItem(
                    label = "Growth",
                    icon = Icons.Default.Spa,
                    selected = activeNavGroup == BottomNavGroupId.GROWTH,
                    onClick = {
                        haptic.performIfEnabled(style.hapticsEnabled)
                        onSelectRoute(SanctuaryRoute.GROWTH)
                    },
                    modifier = Modifier.weight(1f)
                )
                BottomNavTabItem(
                    label = "Insights",
                    icon = Icons.Default.Analytics,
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

@Composable
private fun BottomNavTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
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
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.secondary)
            )
            Box(modifier = Modifier.height(2.dp))
        }
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun FloatingToastBanner(
    message: String?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(visible = !message.isNullOrBlank(), modifier = modifier) {
        Surface(
            modifier = Modifier.semantics {
                liveRegion = LiveRegionMode.Polite
            },
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = message.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
