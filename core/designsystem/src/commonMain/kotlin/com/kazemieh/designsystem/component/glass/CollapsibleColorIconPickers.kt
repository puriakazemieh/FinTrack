package com.kazemieh.designsystem.component.glass

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.LocalGlassColors
import com.kazemieh.designsystem.component.FintrackLabelMediumText
import com.kazemieh.designsystem.picker.PickableIcon
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.label_color
import fintrack.core.designsystem.generated.resources.label_icon
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * Collapsible Color & Icon picker buttons matching the NoteEditScreen toggle pattern.
 * Panels start collapsed, toggle exclusively, and auto-collapse after a selection is made.
 */
@Composable
fun CollapsibleColorIconPickers(
    colors: List<Color>,
    selectedColorIndex: Int,
    onColorPick: (Int) -> Unit,
    icons: List<PickableIcon>,
    selectedIconIndex: Int,
    onIconPick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    showColorPicker: Boolean = true,
    showIconPicker: Boolean = true
) {
    var expandedPanel by remember { mutableStateOf<PickerPanel?>(null) }
    val activeColor = colors.getOrNull(selectedColorIndex) ?: MaterialTheme.colorScheme.primary
    val activeIcon = icons.getOrNull(selectedIconIndex)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (showColorPicker) {
                PickerTogglePill(
                    label = stringResource(Res.string.label_color),
                    expanded = expandedPanel == PickerPanel.Color,
                    accentColor = activeColor,
                    leading = {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(activeColor)
                                .border(1.dp, LocalGlassColors.current.glassEdgeStrong, CircleShape)
                        )
                    },
                    onClick = {
                        expandedPanel = if (expandedPanel == PickerPanel.Color) null else PickerPanel.Color
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            if (showIconPicker) {
                PickerTogglePill(
                    label = stringResource(Res.string.label_icon),
                    expanded = expandedPanel == PickerPanel.Icon,
                    accentColor = activeColor,
                    leading = {
                        if (activeIcon != null) {
                            Icon(
                                painter = painterResource(activeIcon.resource),
                                contentDescription = null,
                                tint = activeColor,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = null,
                                tint = activeColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    },
                    onClick = {
                        expandedPanel = if (expandedPanel == PickerPanel.Icon) null else PickerPanel.Icon
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (showColorPicker) {
            AnimatedVisibility(
                visible = expandedPanel == PickerPanel.Color,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                ColorSwatches(
                    colors = colors,
                    pickedIndex = selectedColorIndex,
                    onColorPick = { index ->
                        onColorPick(index)
                        expandedPanel = null
                    }
                )
            }
        }

        if (showIconPicker) {
            AnimatedVisibility(
                visible = expandedPanel == PickerPanel.Icon,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                IconGrid(
                    icons = icons,
                    pickedIndex = selectedIconIndex,
                    color = activeColor,
                    onIconPick = { index ->
                        onIconPick(index)
                        expandedPanel = null
                    }
                )
            }
        }
    }
}

private enum class PickerPanel { Color, Icon }

@Composable
private fun PickerTogglePill(
    label: String,
    expanded: Boolean,
    accentColor: Color,
    leading: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glassColors = LocalGlassColors.current
    val shape = RoundedCornerShape(14.dp)
    val bgColor = if (expanded) accentColor.copy(alpha = 0.14f) else glassColors.glass
    val borderColor = if (expanded) accentColor.copy(alpha = 0.45f) else glassColors.glassEdge

    Row(
        modifier = modifier
            .heightIn(min = 46.dp)
            .clip(shape)
            .background(bgColor)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            leading()
            FintrackLabelMediumText(
                text = label,
                fontWeight = if (expanded) FontWeight.Bold else FontWeight.Medium,
                color = if (expanded) glassColors.text else glassColors.text2
            )
        }
        Icon(
            imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
            contentDescription = null,
            tint = glassColors.text3,
            modifier = Modifier.size(18.dp)
        )
    }
}
