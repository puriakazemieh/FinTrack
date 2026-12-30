package com.kazemieh.designsystem.component.surface

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackLabelLargeText
import com.kazemieh.designsystem.component.FintrackLabelMediumText

/** A single actionable tool shown inside a [ToolGroupSection]. */
data class ToolEntry(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

/**
 * A titled group of tools rendered as a 3-column grid of cardSurface cards.
 *
 * The section header carries a colored accent dot and the tool icons are tinted
 * with the same [accent], so each category reads as a distinct band while the
 * cards stay visually consistent. Built as a plain (non-lazy) column so several
 * sections can be stacked inside a single scroll container.
 */
@Composable
fun ToolGroupSection(
    title: String,
    accent: Color,
    items: List<ToolEntry>,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    if (items.isEmpty() && action == null) return
    val surfaceColors = LocalFintrackColors.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FintrackLabelLargeText(
                modifier = Modifier.weight(1f),
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = surfaceColors.text
            )
            action?.invoke()
        }

        items.chunked(3).forEach { rowItems ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                rowItems.forEach { entry ->
                    ToolCard(
                        entry = entry,
                        accent = accent,
                        modifier = Modifier.weight(1f)
                    )
                }
                // Pad the last row so cards keep a consistent width.
                repeat(3 - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ToolCard(
    entry: ToolEntry,
    accent: Color,
    modifier: Modifier = Modifier
) {
    FintrackCard(
        modifier = modifier.heightIn(min = 96.dp),
        onClick = entry.onClick,
        padding = 0.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = entry.icon,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = accent
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            FintrackLabelMediumText(
                text = entry.label,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }
    }
}
