package com.kazemieh.designsystem.component.surface

import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.LocalFintrackColors

@Composable
fun FintrackCard(
    modifier: Modifier = Modifier,
    tone: CardTone = CardTone.Default,
    padding: Dp = 16.dp,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    shape: Shape = MaterialTheme.shapes.large,
    content: @Composable () -> Unit
) {
    val surfaceColors = LocalFintrackColors.current

    val backgroundColor = when (tone) {
        CardTone.Default -> surfaceColors.cardSurface
        CardTone.Strong -> surfaceColors.selectedSurface
        CardTone.Error -> MaterialTheme.colorScheme.errorContainer
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(if (enabled) backgroundColor else surfaceColors.raisedSurface)
            .then(if (onClick == null) Modifier else Modifier.clickable(enabled = enabled, onClick = onClick))
            .padding(padding)
    ) {
        content()
    }
}

enum class CardTone {
    Default, Strong, Error
}
