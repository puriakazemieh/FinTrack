package com.kazemieh.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.CalendarSystem
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.surface.SheetFrame
import fintrack.core.designsystem.generated.resources.Res
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import fintrack.core.designsystem.generated.resources.save_
import fintrack.core.designsystem.generated.resources.label_calendar_fa
import fintrack.core.designsystem.generated.resources.label_gregorian
import fintrack.core.designsystem.generated.resources.label_jalali
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarSettingsBottomSheet(
    selectedCalendarSystem: CalendarSystem,
    onCalendarSelected: (CalendarSystem) -> Unit,
    onDismiss: () -> Unit,
) {
    var selection by rememberSaveable(selectedCalendarSystem) { mutableStateOf(selectedCalendarSystem.name) }
    SheetFrame(
        title = stringResource(Res.string.label_calendar_fa),
        onDismiss = onDismiss,
        isFullScreen = false,
        primaryButtonText = stringResource(Res.string.save_),
        onPrimaryClick = { onCalendarSelected(CalendarSystem.valueOf(selection)) },
    ) {
        Column(
            modifier = Modifier.selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CalendarSystem.entries.forEach { calendarSystem ->
                val isSelected = calendarSystem.name == selection
                val label = when (calendarSystem) {
                    CalendarSystem.JALALI -> stringResource(Res.string.label_jalali)
                    CalendarSystem.GREGORIAN -> stringResource(Res.string.label_gregorian)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
                        .heightIn(min = 54.dp)
                        .selectable(
                            selected = isSelected,
                            role = Role.RadioButton,
                            onClick = { selection = calendarSystem.name }
                        )
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = isSelected,
                        onClick = null,
                    )
                    Spacer(Modifier.width(8.dp))
                    FintrackBodyMediumText(text = label)
                }
            }
        }
    }
}
