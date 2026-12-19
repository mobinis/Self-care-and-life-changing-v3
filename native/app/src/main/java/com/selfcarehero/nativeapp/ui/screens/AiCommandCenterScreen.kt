package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.screens.studio.AiHubV3Screen

/**
 * Primary route entry point for the AI Hub & Agent Harness V3.
 * Delegates cleanly to [AiHubV3Screen] with zero unreachable legacy dead code.
 */
@Composable
fun AiCommandCenterScreen(
    viewModel: SanctuaryViewModel,
    originRouteId: String,
    originGrowthHubId: String?,
    onOpenStudio: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    AiHubV3Screen(
        viewModel = viewModel,
        originRouteId = originRouteId,
        originGrowthHubId = originGrowthHubId,
        onOpenStudio = onOpenStudio,
        modifier = modifier
    )
}
