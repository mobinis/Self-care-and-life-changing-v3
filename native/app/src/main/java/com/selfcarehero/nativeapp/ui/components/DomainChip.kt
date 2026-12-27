package com.selfcarehero.nativeapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Chip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

// Domain status chip with color-coded confidence
@Composable
fun DomainChip(
    domain: String,
    confidence: Int,
    modifier: Modifier = Modifier
) {
    // Color based on confidence level
    val confidenceColor = when (confidence) {
        in 80..100 -> MaterialTheme.colorScheme.success
        in 50..79 -> MaterialTheme.colorScheme.primary
        in 0..49 -> MaterialTheme.colorScheme.warning
        else -> MaterialTheme.colorScheme.onSurface
    }
    
    Chip(
        modifier = modifier
            .size(56.dp),
        backgroundColor = confidenceColor.copy(alpha = 0.15f),
        border = BorderStroke(
            1.dp,
            color = confidenceColor.copy(alpha = 0.3f)
        ),
        onClick = {
            // Navigate to domain-specific learning
        },
        avatar = {
            Text(
                text = domain.first().uppercase(),
                style = MaterialTheme.typography.bodySmall,
                color = confidenceColor
            )
        },
        label = {
            Box(
                modifier = Modifier.padding(4.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = domain,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = confidenceColor
                )
            }
        }
    )
}
