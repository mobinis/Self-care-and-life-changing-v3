package com.selfcarehero.nativeapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
    
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = confidenceColor.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, confidenceColor.copy(alpha = 0.3f))
    ) {
        Text(
            text = domain,
            style = MaterialTheme.typography.labelMedium,
            color = confidenceColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}
