package com.kazemieh.designsystem.component.picker

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackTitleLargeText
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.component.surface.NumberKeypad
import com.kazemieh.designsystem.component.surface.SheetFrame
import com.kazemieh.designsystem.component.surface.Tabs
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FintrackTimePickerBottomSheet(
    openSheet: MutableState<Boolean>,
    initialTime: String = "00:00",
    onConfirm: (String) -> Unit
) {
    if (!openSheet.value) return
    val parts = initialTime.map { it.digitToIntOrNull()?.digitToChar() ?: it }.joinToString("").split(':')
    val initialHour = parts.first().toIntOrNull()?.coerceIn(0, 23) ?: 0
    val initialMinute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
    var hour by rememberSaveable(initialTime) { mutableStateOf(initialHour) }
    var minute by rememberSaveable(initialTime) { mutableStateOf(initialMinute) }
    var editingHour by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var draft by rememberSaveable { mutableStateOf("") }
    val colors = LocalFintrackColors.current

    fun toggleField(isHour: Boolean) {
        editingHour = if (editingHour == isHour) null else isHour
        draft = ""
    }

    SheetFrame(
        title = stringResource(Res.string.picker_time_title),
        onDismiss = { openSheet.value = false },
        closeAtEnd = true,
        primaryButtonText = stringResource(Res.string.picker_confirm_time),
        onPrimaryClick = {
            onConfirm("${twoDigits(hour)}:${twoDigits(minute)}")
            openSheet.value = false
        }
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FintrackBodyMediumText(
                    stringResource(Res.string.picker_hour_minute),
                    color = colors.text2,
                    fontWeight = FontWeight.Bold
                )
                val hourLabel = stringResource(Res.string.label_hour)
                val minuteLabel = stringResource(Res.string.label_minute)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ClockNumber(hour, hourLabel, editingHour == true) { toggleField(true) }
                        FintrackTitleLargeText(":", color = colors.accent, fontSize = 36.sp,
                            fontWeight = FontWeight.ExtraBold)
                        ClockNumber(minute, minuteLabel, editingHour == false) { toggleField(false) }
                    }
                }
            }

            Tabs(
                listOf(stringResource(Res.string.picker_morning), stringResource(Res.string.picker_afternoon)),
                active = if (hour < 12) 0 else 1,
                onChange = { halfDay ->
                    hour = hour % 12 + halfDay * 12
                    draft = ""
                    editingHour = null
                }
            )

            editingHour?.let { isHour ->
                val limit = if (isHour) 23 else 59
                FintrackBodyMediumText(
                    stringResource(if (isHour) Res.string.label_hour else Res.string.label_minute),
                    color = colors.text2
                )
                fun nextDraft(key: String?): String? {
                    if (key == null) return draft.takeIf { it.isNotEmpty() }?.dropLast(1)
                    if (key.length != 1 || draft.length >= 2) return null
                    val candidate = draft + key
                    return candidate.takeIf { (it.toIntOrNull() ?: -1) in 0..limit }
                }
                NumberKeypad(
                    modifier = Modifier.fillMaxWidth(),
                    isKeyEnabled = { nextDraft(it) != null },
                    onKey = { key ->
                        nextDraft(key)?.let { input ->
                            draft = input
                            val value = input.toIntOrNull() ?: 0
                            if (isHour) hour = value else minute = value
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun ClockNumber(value: Int, label: String, editing: Boolean, onClick: () -> Unit) {
    val colors = LocalFintrackColors.current
    val text = localizedDigits(twoDigits(value))
    FintrackTitleLargeText(
        text,
        modifier = Modifier.heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .then(if (editing) Modifier.background(colors.accentSoft) else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "$label $text" }
            .padding(horizontal = 8.dp),
        fontSize = 36.sp,
        color = colors.accent,
        fontWeight = FontWeight.ExtraBold
    )
}

private fun twoDigits(value: Int): String = value.toString().padStart(2, '0')
