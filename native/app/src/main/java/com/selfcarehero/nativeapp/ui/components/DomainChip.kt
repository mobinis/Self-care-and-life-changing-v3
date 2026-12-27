package com.selfcarehero.nativeapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle

// Domain status chip with color-coded confidence
@Composable
fun DomainChip(
    domain: String,
    confidence: Int,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    // Color based on confidence level
    val confidenceColor = when (confidence) {
        in 80..100 -> style.ok
        in 50..79 -> style.ember
        in 0..49 -> style.warn
        else -> style.text2
    }
    
    Surface(
        modifier = modifier.semantics {
            contentDescription = "$domain, confidence $confidence percent"
        },
        shape = RoundedCornerShape(style.controlCorner),
        color = confidenceColor.copy(alpha = 0.14f),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, confidenceColor.copy(alpha = 0.35f))
    ) {
        Text(
            text = domain,
            style = MaterialTheme.typography.labelMedium,
            color = confidenceColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .heightIn(min = 32.dp)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}
