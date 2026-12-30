package com.kazemieh.designsystem.component.surface

import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.FintrackButton
import androidx.compose.foundation.layout.fillMaxWidth
import com.kazemieh.designsystem.LocalFintrackColors
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.component.FintrackLabelLargeText

/**
 * 2.8 Fab / FabBtn — floating "add" pill
 */
@Composable
fun Fab(
    label: String,
    icon: Painter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(LocalFintrackColors.current.action)
            .clickable(onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painter = icon,
                contentDescription = null,
                tint = LocalFintrackColors.current.onAction,
                modifier = Modifier.size(20.dp)
            )
            FintrackLabelLargeText(
                text = label,
                fontWeight = FontWeight.W700,
                color = LocalFintrackColors.current.onAction
            )
        }
    }
}

@Composable
fun ListAddButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)
            .padding(horizontal = LocalSpacing.current.pageInset, vertical = 12.dp)
    ) {
        FintrackButton(text = label, onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp))
    }
}
