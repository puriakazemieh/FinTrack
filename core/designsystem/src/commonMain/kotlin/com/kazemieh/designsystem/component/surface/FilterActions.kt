package com.kazemieh.designsystem.component.surface

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackLabelMediumText
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.add_new_item
import fintrack.core.designsystem.generated.resources.all
import org.jetbrains.compose.resources.stringResource

@Composable
fun FilterActions(all: Boolean, onToggleAll: () -> Unit, onAdd: () -> Unit) {
    val colors = LocalFintrackColors.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween) {
        Chip(active = all, filledSelection = true, onClick = onToggleAll) {
            FintrackLabelMediumText(stringResource(Res.string.all),
                color = if (all) colors.onAction else colors.text)
        }
        IconButton(onClick = onAdd) {
            Icon(DesignIcons.Plus, stringResource(Res.string.add_new_item), Modifier.size(21.dp), tint = colors.accent)
        }
    }
}
