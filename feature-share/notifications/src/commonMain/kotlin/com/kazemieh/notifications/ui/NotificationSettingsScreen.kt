package com.kazemieh.notifications.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.toPersianDigits
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.FintrackBodyLargeText
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackBodySmallText
import com.kazemieh.designsystem.component.FintrackButton
import com.kazemieh.designsystem.component.FintrackLabelLargeText
import com.kazemieh.designsystem.component.picker.FintrackTimePickerBottomSheet
import com.kazemieh.designsystem.component.surface.CardTone
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.FintrackScreen
import com.kazemieh.designsystem.component.surface.Switch
import com.kazemieh.designsystem.component.surface.WidgetCard
import fintrack.core.designsystem.generated.resources.*
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.cancell_
import fintrack.core.designsystem.generated.resources.confirm
import fintrack.core.designsystem.generated.resources.finance_reminders
import fintrack.core.designsystem.generated.resources.label_quick_add_notification
import fintrack.core.designsystem.generated.resources.notif_channels_title
import fintrack.core.designsystem.generated.resources.notif_check_due_title
import fintrack.core.designsystem.generated.resources.notif_debt_label
import fintrack.core.designsystem.generated.resources.notif_fixed_expense_label
import fintrack.core.designsystem.generated.resources.notif_hide_lockscreen_desc
import fintrack.core.designsystem.generated.resources.notif_notes_label
import fintrack.core.designsystem.generated.resources.notif_open_system_settings
import fintrack.core.designsystem.generated.resources.notif_permission_rationale
import fintrack.core.designsystem.generated.resources.notif_quiet_end_label
import fintrack.core.designsystem.generated.resources.notif_quiet_hours
import fintrack.core.designsystem.generated.resources.notif_quiet_hours_desc
import fintrack.core.designsystem.generated.resources.notif_quiet_start_label
import fintrack.core.designsystem.generated.resources.notif_shopping_label
import fintrack.core.designsystem.generated.resources.notif_system_settings_desc
import fintrack.core.designsystem.generated.resources.notif_system_settings_title
import fintrack.core.designsystem.generated.resources.section_notifications
import fintrack.core.designsystem.generated.resources.setting_push_notifications
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationSettingsScreen(
    onBack: () -> Unit,
    viewModel: NotificationSettingsViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val space = LocalSpacing.current
    val shouldShowRationale = rememberShouldShowNotificationRationale()

    val showTimePicker = remember { mutableStateOf(false) }
    var showMore by rememberSaveable { mutableStateOf(false) }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    LaunchedEffect(showMore) { listState.scrollToItem(0) }
    var pickingStartTime by remember { mutableStateOf(true) }

    NotificationPermissionLauncher(
        trigger = state.triggerSystemPermissionRequest,
        onResult = { granted ->
            viewModel.onIntent(NotificationSettingsIntent.OnPermissionResult(granted))
        }
    )

    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
        viewModel.onIntent(NotificationSettingsIntent.RefreshPermissionStatus(shouldShowRationale))
    }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                NotificationSettingsEffect.RequestNotificationPermission -> {
                    // This intent is now handled via state trigger
                }

                is NotificationSettingsEffect.ShowMessage -> {
                }
            }
        }
    }

    FintrackTimePickerBottomSheet(
        openSheet = showTimePicker,
        initialTime = if (pickingStartTime) state.quietStart else state.quietEnd,
        onConfirm = { time ->
            if (pickingStartTime) {
                viewModel.onIntent(NotificationSettingsIntent.SetQuietStart(time))
            } else {
                viewModel.onIntent(NotificationSettingsIntent.SetQuietEnd(time))
            }
        }
    )

    FintrackScreen(
        title = stringResource(Res.string.section_notifications),
        trailingContent = {
            IconButton(onClick = { showMore = !showMore }) {
                Icon(DesignIcons.Ellipsis, stringResource(Res.string.settings_more))
            }
        },
        onBack = onBack,
        floatingActionButton = {
            FintrackButton(
                text = stringResource(Res.string.notifications_save),
                onClick = onBack,
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = space.pageInset, vertical = 12.dp)
            )
        }
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(horizontal = space.pageInset),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 100.dp) // Matching profile content padding
        ) {
            if (showMore) {
                item {
                    WidgetCard(title = stringResource(Res.string.notif_channels_title)) {
                        NotificationSettingItem(
                            title = stringResource(Res.string.notif_shopping_label),
                            on = state.isShoppingNotifEnabled,
                            onToggle = { viewModel.onIntent(NotificationSettingsIntent.ToggleShoppingNotif) }
                        )
                        NotificationSettingItem(
                            title = stringResource(Res.string.notif_notes_label),
                            on = state.isNotesNotifEnabled,
                            onToggle = { viewModel.onIntent(NotificationSettingsIntent.ToggleNotesNotif) }
                        )
                        NotificationSettingItem(
                            title = stringResource(Res.string.label_quick_add_notification),
                            on = state.isQuickAddNotifEnabled,
                            onToggle = { viewModel.onIntent(NotificationSettingsIntent.ToggleQuickAddNotif) }
                        )
                    }
                }

                item {
                    WidgetCard(title = stringResource(Res.string.notif_system_settings_title)) {
                        Column(
                            modifier = Modifier.padding(horizontal = space.medium, vertical = space.small),
                            verticalArrangement = Arrangement.spacedBy(space.medium)
                        ) {
                            FintrackBodySmallText(
                                text = stringResource(Res.string.notif_system_settings_desc),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FintrackButton(
                                text = stringResource(Res.string.notif_open_system_settings),
                                onClick = { viewModel.onIntent(NotificationSettingsIntent.OpenSystemSettings) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                item {
                    WidgetCard(title = stringResource(Res.string.notif_quiet_hours)) {
                        Column(modifier = Modifier.padding(horizontal = space.medium, vertical = space.small)) {
                            FintrackBodySmallText(
                                text = stringResource(Res.string.notif_quiet_hours_desc),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        NotificationSettingItem(
                            title = stringResource(Res.string.notif_quiet_hours),
                            on = state.isQuietHoursEnabled,
                            onToggle = { viewModel.onIntent(NotificationSettingsIntent.ToggleQuietHours) }
                        )
                        if (state.isQuietHoursEnabled) {
                            TimePickerItem(
                                title = stringResource(Res.string.notif_quiet_start_label),
                                time = state.quietStart,
                                onClick = {
                                    pickingStartTime = true
                                    showTimePicker.value = true
                                }
                            )
                            TimePickerItem(
                                title = stringResource(Res.string.notif_quiet_end_label),
                                time = state.quietEnd,
                                onClick = {
                                    pickingStartTime = false
                                    showTimePicker.value = true
                                }
                            )
                        }
                    }
                }
            }
            if (state.showPermissionRationale) {
                item {
                    PermissionRationaleCard(
                        onRequestPermission = {
                            viewModel.onIntent(
                                NotificationSettingsIntent.RequestPermission(
                                    shouldShowRationale
                                )
                            )
                        },
                        onDismiss = { viewModel.onIntent(NotificationSettingsIntent.DismissPermissionRationale) }
                    )
                }
            }

            item {
                WidgetCard(title = stringResource(Res.string.finance_reminders)) {
                    NotificationSettingItem(
                        title = stringResource(Res.string.notif_check_due_title),
                        on = state.isChequeNotifEnabled,
                        onToggle = { viewModel.onIntent(NotificationSettingsIntent.ToggleChequeNotif) }
                    )
                    NotificationSettingItem(
                        title = stringResource(Res.string.notifications_installment),
                        on = state.isInstallmentNotifEnabled,
                        onToggle = { viewModel.onIntent(NotificationSettingsIntent.ToggleInstallmentNotif) }
                    )
                    NotificationSettingItem(
                        title = stringResource(Res.string.notif_debt_label),
                        on = state.isDebtNotifEnabled,
                        onToggle = { viewModel.onIntent(NotificationSettingsIntent.ToggleDebtNotif) }
                    )
                    NotificationSettingItem(
                        title = stringResource(Res.string.notif_fixed_expense_label),
                        on = state.isFixedExpenseNotifEnabled,
                        onToggle = { viewModel.onIntent(NotificationSettingsIntent.ToggleFixedExpenseNotif) }
                    )
                    NotificationSettingItem(
                        title = stringResource(Res.string.notifications_budget),
                        on = state.isBudgetNotifEnabled,
                        onToggle = { viewModel.onIntent(NotificationSettingsIntent.ToggleBudgetNotif) }
                    )
                    NotificationSettingItem(
                        title = stringResource(Res.string.notifications_bank),
                        on = state.isBankReceiptNotifEnabled,
                        onToggle = { viewModel.onIntent(NotificationSettingsIntent.ToggleBankReceiptNotif) }
                    )
                }
            }

            item {
                WidgetCard(title = stringResource(Res.string.notifications_lock_header)) {
                    NotificationSettingItem(
                        title = stringResource(Res.string.notifications_private),
                        on = state.isHideLockscreenSensitiveEnabled,
                        onToggle = { viewModel.onIntent(NotificationSettingsIntent.ToggleHideLockscreenSensitive) }
                    )
                }
            }
            item {
                FintrackBodySmallText(
                    text = stringResource(if (state.isHideLockscreenSensitiveEnabled)
                        Res.string.notifications_example else Res.string.notif_hide_lockscreen_desc),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.large)
                        .padding(14.dp)
                )
            }

        }
    }
}

@Composable
fun NotificationSettingItem(
    title: String,
    on: Boolean,
    onToggle: (Boolean) -> Unit
) {
    val space = LocalSpacing.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = on,
                role = Role.Switch,
                onValueChange = { onToggle(!on) }
            )
            .heightIn(min = 54.dp).padding(horizontal = space.medium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FintrackBodyLargeText(
            text = title,
            modifier = Modifier.weight(1f)
        )
        Switch(on = on, onToggle = onToggle, interactive = false)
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
            .padding(horizontal = 16.dp, vertical = space.small), // Matching profile field padding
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

@Composable
fun PermissionRationaleCard(
    onRequestPermission: () -> Unit,
    onDismiss: () -> Unit
) {
    val space = LocalSpacing.current
    FintrackCard(
        modifier = Modifier.fillMaxWidth(),
        tone = CardTone.Strong
    ) {
        Column(modifier = Modifier.padding(space.medium)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(space.medium))
                FintrackBodyLargeText(
                    text = stringResource(Res.string.setting_push_notifications),
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(space.small))
            FintrackBodyMediumText(
                text = stringResource(Res.string.notif_permission_rationale),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(space.medium))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    FintrackLabelLargeText(stringResource(Res.string.cancell_))
                }
                Spacer(modifier = Modifier.width(space.small))
                FintrackButton(
                    text = stringResource(Res.string.confirm),
                    onClick = onRequestPermission
                )
            }
        }
    }
}
