package com.kazemieh.settings

import com.kazemieh.designsystem.component.surface.ThemeGrid
import com.kazemieh.designsystem.component.surface.AccentPaletteSection
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.IconButton
import fintrack.core.designsystem.generated.resources.more_details
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.toPersianDigits
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.ThemeMode
import com.kazemieh.designsystem.component.FintrackBodyLargeText
import com.kazemieh.designsystem.component.picker.FintrackTimePickerBottomSheet
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.FintrackScreen
import com.kazemieh.designsystem.component.surface.Switch
import com.kazemieh.transaction.ui.main.BalancePreview
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.label_accent_color
import fintrack.core.designsystem.generated.resources.label_theme
import fintrack.core.designsystem.generated.resources.label_theme_dark_time
import fintrack.core.designsystem.generated.resources.notif_quiet_end_label
import fintrack.core.designsystem.generated.resources.notif_quiet_start_label
import fintrack.core.designsystem.generated.resources.theme_apply
import fintrack.core.designsystem.generated.resources.theme_balance_preview
import fintrack.core.designsystem.generated.resources.theme_mode_custom_time
import fintrack.core.designsystem.generated.resources.theme_mode_sunrise_sunset
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ThemeSettingsScreen(
    onBack: () -> Unit,
    viewModel: ThemeSettingsViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val space = LocalSpacing.current

    val showTimePicker = remember { mutableStateOf(false) }
    var pickingStartTime by remember { mutableStateOf(true) }

    FintrackTimePickerBottomSheet(
        openSheet = showTimePicker,
        initialTime = if (pickingStartTime) state.startTime else state.endTime,
        onConfirm = { time ->
            if (pickingStartTime) {
                viewModel.onIntent(ThemeSettingsIntent.SetStartTime(time))
            } else {
                viewModel.onIntent(ThemeSettingsIntent.SetEndTime(time))
            }
        }
    )

    var expanded by remember { mutableStateOf(false) }
    FintrackScreen(
        title = stringResource(Res.string.label_theme),
        onBack = onBack,
        trailingContent = {
            IconButton(onClick = { expanded = !expanded }) {
                Icon(Icons.Default.MoreHoriz, stringResource(Res.string.more_details))
            }
        }
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = space.pageInset),
            verticalArrangement = Arrangement.spacedBy(space.large),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                BalancePreview(stringResource(Res.string.theme_balance_preview))
            }
            item {
                ThemeGrid(
                    selectedTheme = state.selectedTheme,
                    onThemeSelected = { viewModel.onIntent(ThemeSettingsIntent.SelectTheme(it)) },
                    mode = state.selectedMode,
                    onSystem = { viewModel.onIntent(ThemeSettingsIntent.SelectMode(ThemeMode.SYSTEM)) }
                )
            }

            item {
                FintrackBodyLargeText(
                    text = stringResource(Res.string.label_accent_color),
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(space.large))
                AccentPaletteSection(state.selectedAccent, expanded) {
                    viewModel.onIntent(ThemeSettingsIntent.SelectAccent(it))
                }
            }

            item {
                FintrackCard(Modifier.fillMaxWidth(), padding = space.medium) {
                    ThemeModeSection(state.selectedMode) {
                        viewModel.onIntent(ThemeSettingsIntent.SelectMode(it))
                    }
                }
            }

            if (state.selectedMode != ThemeMode.SUNRISE_SUNSET) {
                item {
                    FintrackCard(Modifier.fillMaxWidth(), padding = space.small) {
                        Column {
                            TimePickerItem(
                                title = stringResource(Res.string.notif_quiet_start_label),
                                time = state.startTime,
                                onClick = {
                                    pickingStartTime = true
                                    showTimePicker.value = true
                                }
                            )
                            TimePickerItem(
                                title = stringResource(Res.string.notif_quiet_end_label),
                                time = state.endTime,
                                onClick = {
                                    pickingStartTime = false
                                    showTimePicker.value = true
                                }
                            )
                        }
                    }
                }
            }
        }

        Button(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .padding(horizontal = space.pageInset, vertical = space.large)
                .heightIn(min = 54.dp),
            shape = MaterialTheme.shapes.large,
            onClick = onBack,
            colors = ButtonDefaults.buttonColors(
                containerColor = LocalFintrackColors.current.action,
                contentColor = LocalFintrackColors.current.onAction
            )
        ) {
            FintrackBodyLargeText(
                text = stringResource(Res.string.theme_apply),
                color = LocalFintrackColors.current.onAction,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun ThemeModeSection(
    selectedMode: ThemeMode,
    onModeSelected: (ThemeMode) -> Unit
) {
    val scheduled = selectedMode == ThemeMode.CUSTOM_TIME || selectedMode == ThemeMode.SUNRISE_SUNSET
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .toggleable(scheduled, role = Role.Switch) {
                    onModeSelected(if (it) ThemeMode.CUSTOM_TIME else ThemeMode.MANUAL)
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            FintrackBodyLargeText(
                text = stringResource(Res.string.label_theme_dark_time),
                modifier = Modifier.weight(1f)
            )
            Switch(on = scheduled, onToggle = {}, interactive = false)
        }
        if (scheduled) {
            Column(Modifier.selectableGroup()) {
                ThemeModeItem(
                    stringResource(Res.string.theme_mode_custom_time),
                    selectedMode == ThemeMode.CUSTOM_TIME
                ) { onModeSelected(ThemeMode.CUSTOM_TIME) }
                ThemeModeItem(
                    stringResource(Res.string.theme_mode_sunrise_sunset),
                    selectedMode == ThemeMode.SUNRISE_SUNSET
                ) { onModeSelected(ThemeMode.SUNRISE_SUNSET) }
            }
        }
    }
}

@Composable
fun ThemeModeItem(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val space = LocalSpacing.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = isSelected,
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(horizontal = space.medium, vertical = space.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FintrackBodyLargeText(
            text = label,
            modifier = Modifier.weight(1f),
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
        RadioButton(
            selected = isSelected,
            onClick = null,
            colors = RadioButtonDefaults.colors(
                selectedColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Composable
fun TimePickerItem(
    title: String,
    time: String,
    onClick: () -> Unit
) {
    val space = LocalSpacing.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = space.medium, vertical = space.medium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FintrackBodyLargeText(
            text = title,
            modifier = Modifier.weight(1f)
        )
        FintrackBodyLargeText(
            text = time.toPersianDigits(),
            color = LocalFintrackColors.current.text,
            fontWeight = FontWeight.Bold
        )
    }
}
