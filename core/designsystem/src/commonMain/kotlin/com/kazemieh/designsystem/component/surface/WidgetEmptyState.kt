package com.kazemieh.designsystem.component.surface

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.component.FintrackBodySmallText

/**
 * Shared empty-state block for dashboard widgets: a muted icon over a short line of text, centered.
 * Keeps every widget's "nothing here yet" state visually identical instead of each rolling its own.
 */
@Composable
fun WidgetEmptyState(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(64.dp).background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.large).padding(16.dp)
        )
        FintrackBodySmallText(
            text = text,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
