package com.kazemieh.designsystem.component.surface

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackBodyMediumText

@Composable
fun <T> FormTypeSelector(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    val colors = LocalFintrackColors.current
    Row(
        Modifier.fillMaxWidth().selectableGroup()
            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.medium)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { (option, label) ->
            val active = option == selected
            Box(
                Modifier.weight(1f).heightIn(min = 44.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(if (active) colors.action else Color.Transparent)
                    .selectable(active, role = Role.RadioButton) { onSelect(option) }
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                FintrackBodyMediumText(label, color = if (active) colors.onAction else colors.text2)
            }
        }
    }
}
