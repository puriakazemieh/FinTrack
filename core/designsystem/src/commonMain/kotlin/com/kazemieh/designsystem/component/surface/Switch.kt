package com.kazemieh.designsystem.component.surface

import com.kazemieh.designsystem.LocalFintrackColors
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/**
 * 2.6 Switch — toggle
 */
@Composable
fun Switch(
    on: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactive: Boolean = true,
    checkedTrackColor: Color = LocalFintrackColors.current.action
) {
    val thumbOffset by animateDpAsState(targetValue = if (on) 19.dp else 1.dp, animationSpec = tween(200))
    val trackColor by animateColorAsState(
        targetValue = if (on) checkedTrackColor else MaterialTheme.colorScheme.outlineVariant,
        animationSpec = tween(200)
    )
    val thumbColor by animateColorAsState(
        targetValue = if (on) LocalFintrackColors.current.onAction else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(200)
    )

    Box(
        modifier = modifier
            .size(width = 44.dp, height = 26.dp)
            .clip(CircleShape)
            .background(trackColor)
            .then(
                if (interactive) {
                    Modifier.toggleable(
                        value = on,
                        enabled = enabled,
                        role = Role.Switch,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onValueChange = { onToggle(!on) }
                    )
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 2.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(20.dp)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}
