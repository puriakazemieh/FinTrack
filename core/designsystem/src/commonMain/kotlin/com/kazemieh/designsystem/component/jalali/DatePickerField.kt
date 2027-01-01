package com.kazemieh.designsystem.component.jalali

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.formatCalendarDate
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackOutlinedTextField
import com.kazemieh.jalali.JalaliCalendar
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.date
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerField(
    selectedDate: String? = null,
    labelText: String = stringResource(Res.string.date),
    isError: Boolean = false,
    clickable: Boolean = true,
    disableBeforeDate: Long? = null,
    onDateSelected: (String, Long) -> Unit
) {
    val openSheet = remember { mutableStateOf(false) }
    val calendarSystem = LocalCalendarSystem.current
    val todayTimestamp = JalaliCalendar().toTimestamp()

    JalaliDatePickerBottomSheet(
        openSheet = openSheet,
        disableBeforeDate = if (disableBeforeDate != null)
            JalaliCalendar.fromTimestamp(disableBeforeDate) else null,
        onConfirm = {
            val timestamp = it.toTimestamp()
            onDateSelected(formatCalendarDate(timestamp, calendarSystem), timestamp)
        },
    )

    FintrackOutlinedTextField(
        value = selectedDate
            ?: formatCalendarDate(todayTimestamp, calendarSystem),
        onClick = { if (clickable) openSheet.value = true },
        readOnly = true,
        enabled = false,
        isError = isError,
        label = { FintrackBodyMediumText(text = labelText) }
    )
}

@Composable
fun JalaliDatePickerDialog(
    openDialog: MutableState<Boolean>,
    onConfirm: (JalaliCalendar) -> Unit,
) {
    JalaliDatePickerBottomSheet(openSheet = openDialog, onConfirm = onConfirm)
}
