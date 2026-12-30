package com.kazemieh.designsystem.component.surface

import com.kazemieh.designsystem.LocalFintrackColors
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * 2.8 Chip — selectable pill
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Chip(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    active: Boolean = false,
    dashed: Boolean = false,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    filledSelection: Boolean = false,
    content: @Composable () -> Unit
) {
    val backgroundColor = when {
        active && filledSelection -> LocalFintrackColors.current.action
        active -> MaterialTheme.colorScheme.surfaceVariant
        filledSelection -> MaterialTheme.colorScheme.surfaceVariant
        else -> Color.Transparent
    }
    val borderColor = if (filledSelection) backgroundColor else if (active) color else MaterialTheme.colorScheme.outlineVariant

    Box(
        modifier = modifier

            .clip(RoundedCornerShape(99.dp))
            .semantics { selected = active }
            .combinedClickable(
                enabled = enabled,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .background(backgroundColor)
            .border(
                width = 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(99.dp)
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
