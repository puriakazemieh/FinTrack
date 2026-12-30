package com.kazemieh.designsystem.component.surface

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackLabelLargeText
import com.kazemieh.designsystem.component.FintrackLabelMediumText

/** A single actionable tool shown inside a [ToolGroupSection]. */
data class ToolEntry(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
    val searchLabel: String = label
)

enum class ToolTone { Default, Debt, Assets, Insights }

@Composable
internal fun ToolTone.iconColors(): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    return when (this) {
        ToolTone.Default -> scheme.primary to scheme.primaryContainer
        ToolTone.Debt -> if (dark) Color(0xFFFFB07C) to Color(0xFF462D20)
            else Color(0xFF9F5122) to Color(0xFFFFE9D9)
        ToolTone.Assets -> if (dark) Color(0xFF89CEFF) to Color(0xFF193950)
            else Color(0xFF246497) to Color(0xFFDDEEFF)
        ToolTone.Insights -> if (dark) Color(0xFFBDB0FF) to Color(0xFF302B50)
            else Color(0xFF5652AA) to Color(0xFFEBE9FF)
    }
}

@Composable
fun ToolGroupSection(
    title: String,
    items: List<ToolEntry>,
    tone: ToolTone = ToolTone.Default,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    if (items.isEmpty() && action == null) return
    val (accent, container) = tone.iconColors()
    val surfaceColors = LocalFintrackColors.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = if (action == null) 13.dp else 0.dp, bottom = if (action == null) 8.dp else 0.dp),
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
                        container = container,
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
    container: Color,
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
                    .clip(RoundedCornerShape(17.6.dp))
                    .background(container),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = entry.icon,
                    contentDescription = null,
                    modifier = Modifier.size(23.dp),
                    tint = accent
                )
            }
            Spacer(modifier = Modifier.height(7.dp))
            FintrackLabelMediumText(
                text = entry.label,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }
    }
}
