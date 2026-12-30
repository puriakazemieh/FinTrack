package com.kazemieh.designsystem.component.jalali

import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.window.Dialog
import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.formatCalendarDate
import com.kazemieh.designsystem.FintrackGreen
import com.kazemieh.designsystem.FintrackRed
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackOutlinedTextField
import com.kazemieh.jalali.JalaliCalendar
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.action_select_date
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
    val space = LocalSpacing.current
    if (openDialog.value) {
        val surfaceColors = LocalFintrackColors.current
        Dialog(
            onDismissRequest = { openDialog.value = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = true)
        ) {

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        openDialog.value = false
                    }
                    .padding(horizontal = space.large)
            ) {
                Surface(
                    modifier = Modifier
                        .wrapContentWidth()
                        .wrapContentHeight(),
                    shape = MaterialTheme.shapes.large,
                    tonalElevation = 0.dp,
                    color = surfaceColors.cardSurface
                ) {
                    JalaliCalendarView(
                        openDialog = openDialog,
                        initialDate = null,
                        disableBeforeDate = null,
                        disableAfterDate = null,
                        onSelectDay = { },
                        onConfirm = {
                            onConfirm(it)
                        },
                        backgroundColor = Color.Transparent,
                        dayOfWeekLabelColor = surfaceColors.text3,
                        dropDownColor = surfaceColors.text,
                        selectedIconColor = FintrackGreen,
                        textColorHighlight = FintrackGreen,
                        textColor = surfaceColors.text,
                        textDisabledColor = surfaceColors.text3,
                        cancelBtnColor = FintrackRed,
                        confirmBtnColor = FintrackGreen,
                        todayBtnColor = FintrackGreen,
                        nextPreviousBtnColor = surfaceColors.text
                    )
                }
            }

        }

    }
}
