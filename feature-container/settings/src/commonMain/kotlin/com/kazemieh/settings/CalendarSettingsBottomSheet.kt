@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.kazemieh.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.CalendarSystem
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.surface.RecordGroup
import com.kazemieh.designsystem.component.surface.RecordRow
import com.kazemieh.designsystem.component.surface.SheetFrame
import com.kazemieh.designsystem.component.surface.Tabs
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
fun CalendarSettingsBottomSheet(
    selectedCalendarSystem: CalendarSystem,
    onCalendarSelected: (CalendarSystem) -> Unit,
    onDismiss: () -> Unit,
) {
    var selection by rememberSaveable(selectedCalendarSystem) { mutableStateOf(selectedCalendarSystem.name) }
    val calendars = listOf(CalendarSystem.JALALI, CalendarSystem.GREGORIAN)
    SheetFrame(
        title = stringResource(Res.string.label_calendar_fa),
        onDismiss = onDismiss,
        closeAtEnd = true,
        primaryButtonText = stringResource(Res.string.save_),
        onPrimaryClick = { onCalendarSelected(CalendarSystem.valueOf(selection)) },
    ) {
        Column(Modifier.padding(bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Tabs(
                listOf(stringResource(Res.string.settings_calendar_solar), stringResource(Res.string.label_gregorian)),
                calendars.indexOf(CalendarSystem.valueOf(selection)),
                { selection = calendars[it].name }
            )
            RecordGroup {
                RecordRow(stringResource(Res.string.settings_calendar_week_start)) {
                    FintrackBodyMediumText(stringResource(Res.string.settings_calendar_saturday), fontWeight = FontWeight.SemiBold)
                }
                RecordRow(stringResource(Res.string.settings_calendar_month_start)) {
                    FintrackBodyMediumText(stringResource(Res.string.settings_calendar_first_day), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
