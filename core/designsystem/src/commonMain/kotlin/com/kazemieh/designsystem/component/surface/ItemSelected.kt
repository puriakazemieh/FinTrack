package com.kazemieh.designsystem.component.surface

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.FintrackText3
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.FinTrackLeadingIcon
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.LeadingIconStyle
import com.kazemieh.designsystem.component.model.ItemUi
import com.kazemieh.designsystem.component.model.asString

/**
 * 2.8 ItemSelected — cardSurface row with checkbox
 */
@Composable
fun ItemSelected(
    modifier: Modifier = Modifier,
    isSelected: Boolean,
    item: ItemUi,
    onToggle: () -> Unit
) {
    val space = LocalSpacing.current
    val surfaceColors = com.kazemieh.designsystem.LocalFintrackColors.current

    FintrackCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(modifier),
        onClick = onToggle,
        padding = 10.dp,
        tone = if (isSelected) CardTone.Strong else CardTone.Default
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = MaterialTheme.colorScheme.primary,
                    uncheckedColor = FintrackText3
                )
            )
            Spacer(modifier = Modifier.width(space.small))
            if (item.iconId != null || item.colorId != null) {
                FinTrackLeadingIcon(
                    colorId = item.colorId ?: 1,
                    iconId = item.iconId ?: 1,
                    style = LeadingIconStyle.Badge,
                    size = 38.dp,
                    iconSize = 16.dp,
                    corner = 12.dp
                )
                Spacer(modifier = Modifier.width(space.medium))
            }
            FintrackBodyMediumText(
                text = item.title.asString(),
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) surfaceColors.text else surfaceColors.text2
            )
        }
    }
}
