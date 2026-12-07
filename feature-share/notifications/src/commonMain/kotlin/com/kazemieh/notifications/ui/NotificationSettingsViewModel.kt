package com.kazemieh.notifications.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.domain.usecase.PreferenceUseCases
import com.kazemieh.domain.notification.NotificationManager
import com.kazemieh.preferences.FinTrackPreferences
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.notif_quick_add_action
import fintrack.core.designsystem.generated.resources.notif_quick_add_message
import fintrack.core.designsystem.generated.resources.notif_quick_add_title
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

class NotificationSettingsViewModel(
    private val analytics: com.kazemieh.common.analytics.AnalyticsService,
    private val preferenceUseCases: PreferenceUseCases,
    private val notificationManager: NotificationManager
) : ViewModel() {

    private val _state = MutableStateFlow(NotificationSettingsState())
    val state: StateFlow<NotificationSettingsState> = _state

    private val _effect = Channel<NotificationSettingsEffect>()
    val effect = _effect.receiveAsFlow()

    init {
        loadSettings()
        checkPermission()
    }

    private fun loadSettings() {
        _state.update {
            it.copy(
                isBudgetNotifEnabled = preferenceUseCases.getBooleanPreference(FinTrackPreferences.PREF_NOTIF_BUDGET_ENABLED, true),
                isInstallmentNotifEnabled = preferenceUseCases.getBooleanPreference(FinTrackPreferences.PREF_NOTIF_INSTALLMENT_ENABLED, true),
                isChequeNotifEnabled = preferenceUseCases.getBooleanPreference(FinTrackPreferences.PREF_NOTIF_CHEQUE_ENABLED, true),
                isBankReceiptNotifEnabled = preferenceUseCases.getBooleanPreference(FinTrackPreferences.PREF_NOTIF_BANK_RECEIPT_ENABLED, true),
                isFixedExpenseNotifEnabled = preferenceUseCases.getBooleanPreference(FinTrackPreferences.PREF_NOTIF_FIXED_EXPENSE_ENABLED, true),
                isShoppingNotifEnabled = preferenceUseCases.getBooleanPreference(FinTrackPreferences.PREF_NOTIF_SHOPPING_ENABLED, true),
                isNotesNotifEnabled = preferenceUseCases.getBooleanPreference(FinTrackPreferences.PREF_NOTIF_NOTES_ENABLED, true),
                isDebtNotifEnabled = preferenceUseCases.getBooleanPreference(FinTrackPreferences.PREF_NOTIF_DEBT_ENABLED, true),
                isQuickAddNotifEnabled = preferenceUseCases.getBooleanPreference(FinTrackPreferences.PREF_QUICK_ADD_NOTIF_ENABLED, false),
                isQuietHoursEnabled = preferenceUseCases.getBooleanPreference(FinTrackPreferences.PREF_NOTIF_QUIET_HOURS_ENABLED, false),
                quietStart = preferenceUseCases.getStringPreference(FinTrackPreferences.PREF_NOTIF_QUIET_START, "22:00"),
                quietEnd = preferenceUseCases.getStringPreference(FinTrackPreferences.PREF_NOTIF_QUIET_END, "08:00"),
                isHideLockscreenSensitiveEnabled = preferenceUseCases.getBooleanPreference(FinTrackPreferences.PREF_NOTIF_HIDE_LOCKSCREEN_SENSITIVE, false)
            )
        }
    }

    private fun checkPermission() {
        // Initial check, will be augmented by UI rationale state
        if (!notificationManager.hasPermission()) {
            // Wait for RefreshPermissionStatus from UI
        }
    }

    fun onIntent(intent: NotificationSettingsIntent) {
        when (intent) {
            NotificationSettingsIntent.ToggleBudgetNotif -> {
                if (notificationManager.hasPermission()) {
                    val newValue = !_state.value.isBudgetNotifEnabled
                    preferenceUseCases.setBooleanPreference(FinTrackPreferences.PREF_NOTIF_BUDGET_ENABLED, newValue)
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationSettingsChanged)
                    _state.update { it.copy(isBudgetNotifEnabled = newValue) }
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationSettingToggled("budget", newValue))
                } else {
                    // Trigger flow via UI check
                    _state.update { it.copy(triggerSystemPermissionRequest = true) }
                }
            }
            NotificationSettingsIntent.ToggleInstallmentNotif -> {
                if (notificationManager.hasPermission()) {
                    val newValue = !_state.value.isInstallmentNotifEnabled
                    preferenceUseCases.setBooleanPreference(FinTrackPreferences.PREF_NOTIF_INSTALLMENT_ENABLED, newValue)
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationSettingsChanged)
                    _state.update { it.copy(isInstallmentNotifEnabled = newValue) }
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationSettingToggled("installment", newValue))
                } else {
                    _state.update { it.copy(triggerSystemPermissionRequest = true) }
                }
            }
            NotificationSettingsIntent.ToggleChequeNotif -> {
                if (notificationManager.hasPermission()) {
                    val newValue = !_state.value.isChequeNotifEnabled
                    preferenceUseCases.setBooleanPreference(FinTrackPreferences.PREF_NOTIF_CHEQUE_ENABLED, newValue)
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationSettingsChanged)
                    _state.update { it.copy(isChequeNotifEnabled = newValue) }
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationSettingToggled("cheque", newValue))
                } else {
                    _state.update { it.copy(triggerSystemPermissionRequest = true) }
                }
            }
            NotificationSettingsIntent.ToggleBankReceiptNotif -> {
                if (notificationManager.hasPermission()) {
                    val newValue = !_state.value.isBankReceiptNotifEnabled
                    preferenceUseCases.setBooleanPreference(FinTrackPreferences.PREF_NOTIF_BANK_RECEIPT_ENABLED, newValue)
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationSettingsChanged)
                    _state.update { it.copy(isBankReceiptNotifEnabled = newValue) }
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationSettingToggled("bank_receipt", newValue))
                } else {
                    _state.update { it.copy(triggerSystemPermissionRequest = true) }
                }
            }
            NotificationSettingsIntent.ToggleFixedExpenseNotif -> {
                if (notificationManager.hasPermission()) {
                    val newValue = !_state.value.isFixedExpenseNotifEnabled
                    preferenceUseCases.setBooleanPreference(FinTrackPreferences.PREF_NOTIF_FIXED_EXPENSE_ENABLED, newValue)
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationSettingsChanged)
                    _state.update { it.copy(isFixedExpenseNotifEnabled = newValue) }
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationSettingToggled("fixed_expense", newValue))
                } else {
                    _state.update { it.copy(triggerSystemPermissionRequest = true) }
                }
            }
            NotificationSettingsIntent.ToggleShoppingNotif -> {
                if (notificationManager.hasPermission()) {
                    val newValue = !_state.value.isShoppingNotifEnabled
                    preferenceUseCases.setBooleanPreference(FinTrackPreferences.PREF_NOTIF_SHOPPING_ENABLED, newValue)
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationSettingsChanged)
                    _state.update { it.copy(isShoppingNotifEnabled = newValue) }
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationSettingToggled("shopping", newValue))
                } else {
                    _state.update { it.copy(triggerSystemPermissionRequest = true) }
                }
            }
            NotificationSettingsIntent.ToggleNotesNotif -> {
                if (notificationManager.hasPermission()) {
                    val newValue = !_state.value.isNotesNotifEnabled
                    preferenceUseCases.setBooleanPreference(FinTrackPreferences.PREF_NOTIF_NOTES_ENABLED, newValue)
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationSettingsChanged)
                    _state.update { it.copy(isNotesNotifEnabled = newValue) }
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationSettingToggled("notes", newValue))
                } else {
                    _state.update { it.copy(triggerSystemPermissionRequest = true) }
                }
            }
            NotificationSettingsIntent.ToggleDebtNotif -> {
                if (notificationManager.hasPermission()) {
                    val newValue = !_state.value.isDebtNotifEnabled
                    preferenceUseCases.setBooleanPreference(FinTrackPreferences.PREF_NOTIF_DEBT_ENABLED, newValue)
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationSettingsChanged)
                    _state.update { it.copy(isDebtNotifEnabled = newValue) }
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationSettingToggled("debt", newValue))
                } else {
                    _state.update { it.copy(triggerSystemPermissionRequest = true) }
                }
            }
            NotificationSettingsIntent.ToggleQuickAddNotif -> {
                if (notificationManager.hasPermission()) {
                    val newValue = !_state.value.isQuickAddNotifEnabled
                    preferenceUseCases.setBooleanPreference(FinTrackPreferences.PREF_QUICK_ADD_NOTIF_ENABLED, newValue)
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationSettingsChanged)
                    _state.update { it.copy(isQuickAddNotifEnabled = newValue) }
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationSettingToggled("quick_add", newValue))
                    if (newValue) {
                        viewModelScope.launch {
                            notificationManager.showQuickAddNotification(
                                title = getString(Res.string.notif_quick_add_title),
                                message = getString(Res.string.notif_quick_add_message),
                                actionLabel = getString(Res.string.notif_quick_add_action)
                            )
                        }
                    } else {
                        notificationManager.cancelNotification(NotificationManager.ID_QUICK_ADD)
                    }
                } else {
                    _state.update { it.copy(triggerSystemPermissionRequest = true) }
                }
            }
            NotificationSettingsIntent.ToggleQuietHours -> {
                val newValue = !_state.value.isQuietHoursEnabled
                preferenceUseCases.setBooleanPreference(FinTrackPreferences.PREF_NOTIF_QUIET_HOURS_ENABLED, newValue)
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationSettingsChanged)
                _state.update { it.copy(isQuietHoursEnabled = newValue) }
                analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationSettingToggled("quiet_hours", newValue))
            }
            NotificationSettingsIntent.ToggleHideLockscreenSensitive -> {
                val newValue = !_state.value.isHideLockscreenSensitiveEnabled
                preferenceUseCases.setBooleanPreference(FinTrackPreferences.PREF_NOTIF_HIDE_LOCKSCREEN_SENSITIVE, newValue)
                if (newValue) notificationManager.redactActiveNotifications()
                analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationSettingsChanged)
                _state.update { it.copy(isHideLockscreenSensitiveEnabled = newValue) }
                analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationSettingToggled("hide_lockscreen_sensitive", newValue))
            }
            is NotificationSettingsIntent.SetQuietStart -> {
                preferenceUseCases.setStringPreference(FinTrackPreferences.PREF_NOTIF_QUIET_START, intent.time)
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationSettingsChanged)
                _state.update { it.copy(quietStart = intent.time) }
                analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationSettingToggled("quiet_start", true))
            }
            is NotificationSettingsIntent.SetQuietEnd -> {
                preferenceUseCases.setStringPreference(FinTrackPreferences.PREF_NOTIF_QUIET_END, intent.time)
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationSettingsChanged)
                _state.update { it.copy(quietEnd = intent.time) }
                analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationSettingToggled("quiet_end", true))
            }
            is NotificationSettingsIntent.RefreshPermissionStatus -> {
                _state.update { it.copy(showPermissionRationale = !notificationManager.hasPermission()) }
            }
            is NotificationSettingsIntent.RequestPermission -> {
                analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationPermissionRequested)
                if (intent.isRationaleShown) {
                    _state.update { it.copy(triggerSystemPermissionRequest = true, showPermissionRationale = false) }
                } else {
                    val hasRequestedBefore = preferenceUseCases.getBooleanPreference("has_requested_notif_permission", false)
                    if (hasRequestedBefore && !notificationManager.hasPermission()) {
                        notificationManager.openSettings()
                    } else {
                        _state.update { it.copy(triggerSystemPermissionRequest = true, showPermissionRationale = false) }
                        preferenceUseCases.setBooleanPreference("has_requested_notif_permission", true)
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationSettingsChanged)
                    }
                }
            }
            is NotificationSettingsIntent.OnPermissionResult -> {
                _state.update { it.copy(triggerSystemPermissionRequest = false) }
                analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationPermissionResult(intent.granted))
                if (intent.granted) {
                    _state.update { it.copy(showPermissionRationale = false) }
                }
            }
            NotificationSettingsIntent.OpenSystemSettings -> {
                analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationSettingsChanged)
                notificationManager.openSettings()
            }
            NotificationSettingsIntent.DismissPermissionRationale -> {
                _state.update { it.copy(showPermissionRationale = false) }
            }
        }
    }
}
