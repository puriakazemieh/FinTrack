package com.kazemieh.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.model.SyncResultStatus
import com.kazemieh.common.model.ToolFeature
import com.kazemieh.common.util.DateUtils
import com.kazemieh.designsystem.AppLanguage
import com.kazemieh.designsystem.AppTheme
import com.kazemieh.designsystem.CalendarSystem
import com.kazemieh.designsystem.TextFont
import com.kazemieh.designsystem.TextScale
import com.kazemieh.designsystem.ThemeMode
import com.kazemieh.designsystem.component.SnackbarController
import com.kazemieh.designsystem.component.model.UiText
import com.kazemieh.domain.repository.BackupRepository
import com.kazemieh.domain.repository.SyncSessionRepository
import com.kazemieh.domain.repository.TransactionRepository
import com.kazemieh.domain.usecase.ObserveStreakUseCase
import com.kazemieh.domain.usecase.PreferenceUseCases
import com.kazemieh.lock.LockMode
import com.kazemieh.money.Currency
import com.kazemieh.preferences.FinTrackPreferences
import com.kazemieh.preferences.FinTrackPreferences.Companion.PREF_CURRENCY
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.link_open_failed
import fintrack.core.designsystem.generated.resources.server_logout_failed
import fintrack.core.designsystem.generated.resources.server_signed_out
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

class SettingsViewModel(
    private val analytics: com.kazemieh.common.analytics.AnalyticsService,
    private val preferenceUseCases: PreferenceUseCases,
    private val transactionRepository: TransactionRepository,
    private val observeStreakUseCase: ObserveStreakUseCase,
    private val session: SyncSessionRepository,
    private val backupRepository: BackupRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state

    private val _effect = Channel<SettingsEffect>()
    val effect = _effect.receiveAsFlow()

    init {
        analytics.track(com.kazemieh.common.analytics.ProductEvent.ProfileViewed)
        loadSettings()
        loadProfile()
        loadStats()
        observeThemeChanges()
        observeCurrencyChanges()
        preferenceUseCases.getStringFlow(FinTrackPreferences.PREF_DISABLED_TOOLS, "")
            .onEach { csv ->
                val enabled = ToolFeature.entries.size - ToolFeature.parseDisabled(csv).size
                _state.update { it.copy(toolCount = enabled) }
            }
            .launchIn(viewModelScope)
    }

    private fun loadStats() {
        viewModelScope.launch {
            val count = transactionRepository.getTransactionCount()
            _state.update { it.copy(transactionCount = count.toInt()) }
        }
        observeStreakUseCase()
            .onEach { streak ->
                _state.update { it.copy(activeDays = streak.currentStreak) }
            }
            .launchIn(viewModelScope)
    }

    @OptIn(ExperimentalEncodingApi::class)
    private fun loadProfile() {
        _state.update {
            it.copy(
                firstName = preferenceUseCases.getStringPreference(
                    FinTrackPreferences.PREF_USER_NAME,
                    ""
                ),
                lastName = preferenceUseCases.getStringPreference(
                    FinTrackPreferences.PREF_USER_FAMILY,
                    ""
                ),
                nickname = preferenceUseCases.getStringPreference(
                    FinTrackPreferences.PREF_USER_NICKNAME,
                    ""
                ),
                email = preferenceUseCases.getStringPreference(
                    FinTrackPreferences.PREF_USER_EMAIL,
                    ""
                ),
                phone = preferenceUseCases.getStringPreference(
                    FinTrackPreferences.PREF_USER_PHONE,
                    ""
                ),
                avatar = preferenceUseCases.getStringPreference(
                    FinTrackPreferences.PREF_USER_AVATAR,
                    ""
                ).let { base64 ->
                    if (base64.isNotEmpty()) {
                        try {
                            Base64.decode(base64)
                        } catch (e: Exception) {
                            null
                        }
                    } else null
                }
            )
        }
    }

    private fun loadSettings() {
        val currentThemeName = preferenceUseCases.getStringPreference(
            FinTrackPreferences.PREF_THEME,
            AppTheme.PLAIN_LIGHT.name
        )
        val currentTheme = AppTheme.fromPreference(currentThemeName)

        _state.update {
            it.copy(
                homeCustomized = preferenceUseCases.getStringPreference(
                    FinTrackPreferences.PREF_DASHBOARD_WIDGETS, ""
                ).isNotBlank(),
                isDarkModeEnabled = currentTheme.isDark,
                isFingerprintEnabled = preferenceUseCases.getBooleanPreference(
                    FinTrackPreferences.PREF_BIOMETRIC_ENABLED,
                    false
                ),
                isLockEnabled = preferenceUseCases.getBooleanPreference(
                    FinTrackPreferences.PREF_LOCK_ENABLED,
                    false
                ),
                isBackupEnabled = preferenceUseCases.getBooleanPreference(
                    FinTrackPreferences.PREF_BACKUP,
                    true
                ),
                isSyncEnabled = preferenceUseCases.getBooleanPreference(
                    FinTrackPreferences.PREF_SYNC_ENABLED,
                    true
                ),
                isBalanceHidden = preferenceUseCases.getStringPreference(
                    FinTrackPreferences.PREF_HIDE_BALANCE,
                    "false"
                ).toBoolean(),
                isAnalyticsEnabled = preferenceUseCases.getStringPreference(
                    FinTrackPreferences.PREF_ANALYTICS_CONSENT,
                    com.kazemieh.common.analytics.AnalyticsConsent.GRANTED.name
                ) == com.kazemieh.common.analytics.AnalyticsConsent.GRANTED.name,
                selectedCurrency = preferenceUseCases.getStringPreference(PREF_CURRENCY, "")
                    .let { json ->
                        if (json.isNotEmpty()) {
                            try {
                                Json.decodeFromString<Currency>(json)
                            } catch (e: Exception) {
                                Currency.TOMAN
                            }
                        } else Currency.TOMAN
                    },
                textScale = TextScale.fromName(
                    preferenceUseCases.getStringPreference(
                        FinTrackPreferences.PREF_TEXT_SCALE,
                        TextScale.MEDIUM.name
                    )
                ),
                textFont = TextFont.fromName(
                    preferenceUseCases.getStringPreference(
                        FinTrackPreferences.PREF_TEXT_FONT,
                        TextFont.VAZIRMATN.name
                    )
                ),
                selectedLanguage = AppLanguage.fromLanguageTag(
                    preferenceUseCases.getStringPreference(
                        FinTrackPreferences.PREF_LANGUAGE,
                        AppLanguage.PERSIAN.languageTag
                    )
                ),
                selectedCalendarSystem = CalendarSystem.fromName(
                    preferenceUseCases.getStringPreference(
                        FinTrackPreferences.PREF_CALENDAR_SYSTEM,
                        CalendarSystem.JALALI.name
                    )
                )
            )
        }
    }

    private fun observeCurrencyChanges() {
        preferenceUseCases.getStringFlow(PREF_CURRENCY, "")
            .onEach { json ->
                if (json.isNotEmpty()) {
                    val currency = try {
                        Json.decodeFromString<Currency>(json)
                    } catch (e: Exception) {
                        Currency.TOMAN
                    }
                    _state.update { it.copy(selectedCurrency = currency) }
                }
            }
            .launchIn(viewModelScope)
    }

    private fun observeThemeChanges() {
        preferenceUseCases.getStringFlow(FinTrackPreferences.PREF_THEME, AppTheme.PLAIN_LIGHT.name)
            .onEach { themeName ->
                val theme = AppTheme.fromPreference(themeName)
                _state.update { it.copy(isDarkModeEnabled = theme.isDark) }
            }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: SettingsIntent) {
        when (intent) {
            is SettingsIntent.ToggleDarkMode -> {
                val currentThemeName = preferenceUseCases.getStringPreference(
                    FinTrackPreferences.PREF_THEME,
                    AppTheme.PLAIN_LIGHT.name
                )
                val currentTheme = AppTheme.fromPreference(currentThemeName)

                val currentModeName = preferenceUseCases.getStringPreference(
                    FinTrackPreferences.PREF_THEME_MODE,
                    ThemeMode.MANUAL.name
                )
                val currentMode = try {
                    ThemeMode.valueOf(currentModeName)
                } catch (e: Exception) {
                    ThemeMode.MANUAL
                }

                val newTheme = currentTheme.toggleDark()
                preferenceUseCases.setStringPreference(
                    FinTrackPreferences.PREF_THEME,
                    newTheme.name
                )
                analytics.track(com.kazemieh.common.analytics.ProductEvent.ThemeChanged(newTheme.name))

                // If the user manually toggles, we switch to MANUAL mode to ensure their choice sticks
                if (currentMode != ThemeMode.MANUAL) {
                    preferenceUseCases.setStringPreference(
                        FinTrackPreferences.PREF_THEME_MODE,
                        ThemeMode.MANUAL.name
                    )
                }
            }

            is SettingsIntent.ToggleFingerprint -> {
                if (!_state.value.isLockEnabled) {
                    viewModelScope.launch {
                        _effect.send(SettingsEffect.ShowLockPIN(LockMode.CREATE, true))
                    }
                } else {
                    val newValue = !_state.value.isFingerprintEnabled
                    preferenceUseCases.setBooleanPreference(
                        FinTrackPreferences.PREF_BIOMETRIC_ENABLED,
                        newValue
                    )
                    if (newValue) {
                        analytics.track(com.kazemieh.common.analytics.ProductEvent.AuthBiometricEnabled)
                    } else {
                        analytics.track(com.kazemieh.common.analytics.ProductEvent.AuthBiometricDisabled)
                    }
                    _state.update { it.copy(isFingerprintEnabled = newValue) }
                }
            }

            is SettingsIntent.ToggleBackup -> {
                val newValue = !_state.value.isBackupEnabled
                preferenceUseCases.setBooleanPreference(FinTrackPreferences.PREF_BACKUP, newValue)
                _state.update { it.copy(isBackupEnabled = newValue) }
            }

            is SettingsIntent.ToggleHideBalance -> {
                val newValue = !_state.value.isBalanceHidden
                // Stored as a string so the app root can observe it reactively via getStringFlow.
                preferenceUseCases.setStringPreference(
                    FinTrackPreferences.PREF_HIDE_BALANCE,
                    newValue.toString()
                )
                _state.update { it.copy(isBalanceHidden = newValue) }
            }

            is SettingsIntent.ToggleAnalytics -> {
                val enabled = !_state.value.isAnalyticsEnabled
                val consent = if (enabled) {
                    com.kazemieh.common.analytics.AnalyticsConsent.GRANTED
                } else {
                    com.kazemieh.common.analytics.AnalyticsConsent.DENIED
                }
                preferenceUseCases.setStringPreference(
                    FinTrackPreferences.PREF_ANALYTICS_CONSENT,
                    consent.name
                )
                // Apply immediately; the app-level preference observer keeps it current later.
                analytics.setConsent(consent)
                _state.update { it.copy(isAnalyticsEnabled = enabled) }
            }



            is SettingsIntent.SelectCurrency -> {
                val currencyJson = Json.encodeToString(intent.currency)
                preferenceUseCases.setStringPreference(PREF_CURRENCY, currencyJson)
                analytics.track(com.kazemieh.common.analytics.ProductEvent.BaseCurrencyChanged)
                _state.update { it.copy(selectedCurrency = intent.currency) }
            }

            is SettingsIntent.ToggleLock -> {
                val mode =
                    if (_state.value.isLockEnabled) LockMode.VERIFY_BEFORE_DISABLE else LockMode.CREATE
                viewModelScope.launch {
                    _effect.send(SettingsEffect.ShowLockPIN(mode, false))
                }
            }

            is SettingsIntent.Refresh -> {
                loadProfile()
                viewModelScope.launch {
                    val latest = try {
                        backupRepository.getSyncHistory()
                            .filter { it.status == SyncResultStatus.SUCCESS }
                            .maxOfOrNull { it.timestamp }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        null
                    }
                    val relative = latest?.let { DateUtils.getRelativeTime(it, Clock.System.now().toEpochMilliseconds()) }
                    _state.update { it.copy(lastSyncTime = relative) }
                }
            }

            SettingsIntent.ShowPremiumInfo -> _state.update { it.copy(panel = SettingsPanel.FEATURES) }
            SettingsIntent.ShowTerms -> _state.update { it.copy(panel = SettingsPanel.TERMS) }
            SettingsIntent.ShowPrivacyInfo -> _state.update { it.copy(panel = SettingsPanel.PRIVACY) }
            SettingsIntent.DismissPanel -> _state.update { it.copy(panel = null) }
            SettingsIntent.LinkFailed -> viewModelScope.launch {
                SnackbarController.showMessage(UiText.StringResourceText(Res.string.link_open_failed))
            }

            is SettingsIntent.SetLockState -> {
                preferenceUseCases.setBooleanPreference(
                    FinTrackPreferences.PREF_LOCK_ENABLED,
                    intent.isEnabled
                )
                if (!intent.isEnabled) {
                    preferenceUseCases.setBooleanPreference(
                        FinTrackPreferences.PREF_BIOMETRIC_ENABLED,
                        false
                    )
                    _state.update { it.copy(isLockEnabled = false, isFingerprintEnabled = false) }
                } else {
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.AppLockedTimeout)
                    _state.update { it.copy(isLockEnabled = true) }
                }
            }

            SettingsIntent.ShowTextSettingsSheet -> {
                _state.update { it.copy(showTextSettingsSheet = true) }
            }
            SettingsIntent.HideTextSettingsSheet -> {
                _state.update { it.copy(showTextSettingsSheet = false) }
            }
            is SettingsIntent.SetTextScale -> {
                preferenceUseCases.setStringPreference(
                    FinTrackPreferences.PREF_TEXT_SCALE,
                    intent.scale.name
                )
                _state.update { it.copy(textScale = intent.scale) }
            }
            is SettingsIntent.SetDigits -> {
                preferenceUseCases.setStringPreference(FinTrackPreferences.PREF_PERSIAN_DIGITS, intent.persian.toString())
            }
            is SettingsIntent.SetTextFont -> {
                preferenceUseCases.setStringPreference(
                    FinTrackPreferences.PREF_TEXT_FONT,
                    intent.font.name
                )
                _state.update { it.copy(textFont = intent.font) }
            }
            SettingsIntent.ShowLanguageSettingsSheet -> {
                _state.update { it.copy(showLanguageSettingsSheet = true) }
            }
            SettingsIntent.HideLanguageSettingsSheet -> {
                _state.update { it.copy(showLanguageSettingsSheet = false) }
            }
            is SettingsIntent.SetLanguage -> {
                preferenceUseCases.setStringPreference(
                    FinTrackPreferences.PREF_LANGUAGE,
                    intent.language.languageTag
                )
                _state.update {
                    it.copy(
                        selectedLanguage = intent.language,
                        showLanguageSettingsSheet = false
                    )
                }
            }
            SettingsIntent.ShowCalendarSettingsSheet -> {
                _state.update { it.copy(showCalendarSettingsSheet = true) }
            }
            SettingsIntent.HideCalendarSettingsSheet -> {
                _state.update { it.copy(showCalendarSettingsSheet = false) }
            }
            is SettingsIntent.SetCalendarSystem -> {
                preferenceUseCases.setStringPreference(
                    FinTrackPreferences.PREF_CALENDAR_SYSTEM,
                    intent.calendarSystem.name
                )
                _state.update {
                    it.copy(
                        selectedCalendarSystem = intent.calendarSystem,
                        showCalendarSettingsSheet = false
                    )
                }
            }

            SettingsIntent.Logout -> {
                val panel = if (session.hasCredential()) SettingsPanel.LOGOUT else SettingsPanel.LOCAL
                _state.update { it.copy(panel = panel) }
            }
            SettingsIntent.ConfirmLogout -> {
                if (_state.value.panel != SettingsPanel.LOGOUT) return
                val result = runCatching { session.signOut() }
                _state.update { it.copy(panel = null, isSyncEnabled = false) }
                viewModelScope.launch {
                    val message = if (result.isSuccess) Res.string.server_signed_out else Res.string.server_logout_failed
                    SnackbarController.showMessage(UiText.StringResourceText(message))
                }
            }
        }
    }
}

enum class SettingsPanel { FEATURES, TERMS, PRIVACY, LOGOUT, LOCAL }

data class SettingsState(
    val panel: SettingsPanel? = null,
    val homeCustomized: Boolean = false,
    val firstName: String = "",
    val lastName: String = "",
    val nickname: String = "",
    val email: String = "",
    val phone: String = "",
    val avatar: ByteArray? = null,
    val isDarkModeEnabled: Boolean = false,
    val isFingerprintEnabled: Boolean = false,
    val isLockEnabled: Boolean = false,
    val isBackupEnabled: Boolean = true,

    val isSyncEnabled: Boolean = true,
    val isBalanceHidden: Boolean = false,
    val isAnalyticsEnabled: Boolean = false,
    val lastSyncTime: String? = null,
    val selectedCurrency: Currency = Currency.TOMAN,
    val textScale: TextScale = TextScale.MEDIUM,
    val textFont: TextFont = TextFont.VAZIRMATN,
    val showTextSettingsSheet: Boolean = false,
    val selectedLanguage: AppLanguage = AppLanguage.PERSIAN,
    val showLanguageSettingsSheet: Boolean = false,
    val selectedCalendarSystem: CalendarSystem = CalendarSystem.JALALI,
    val showCalendarSettingsSheet: Boolean = false,
    val transactionCount: Int = 0,
    val activeDays: Int = 0,
    val toolCount: Int = ToolFeature.entries.size,
    val isLoading: Boolean = false
)

sealed interface SettingsIntent {
    data object Refresh : SettingsIntent
    data object ShowPremiumInfo : SettingsIntent
    data object ShowTextSettingsSheet : SettingsIntent
    data object HideTextSettingsSheet : SettingsIntent
    data class SetTextScale(val scale: TextScale) : SettingsIntent
    data class SetDigits(val persian: Boolean) : SettingsIntent
    data class SetTextFont(val font: TextFont) : SettingsIntent
    data object ShowLanguageSettingsSheet : SettingsIntent
    data object HideLanguageSettingsSheet : SettingsIntent
    data class SetLanguage(val language: AppLanguage) : SettingsIntent
    data object ShowCalendarSettingsSheet : SettingsIntent
    data object HideCalendarSettingsSheet : SettingsIntent
    data class SetCalendarSystem(val calendarSystem: CalendarSystem) : SettingsIntent
    data object ToggleDarkMode : SettingsIntent
    data object ToggleFingerprint : SettingsIntent
    data object ToggleBackup : SettingsIntent
    data object ToggleHideBalance : SettingsIntent
    data object ToggleAnalytics : SettingsIntent

    data class SelectCurrency(val currency: Currency) : SettingsIntent
    data object ToggleLock : SettingsIntent
    data class SetLockState(val isEnabled: Boolean) : SettingsIntent
    data object Logout : SettingsIntent
    data object ConfirmLogout : SettingsIntent
    data object DismissPanel : SettingsIntent
    data object ShowTerms : SettingsIntent
    data object ShowPrivacyInfo : SettingsIntent
    data object LinkFailed : SettingsIntent
}

sealed interface SettingsEffect {
    data class ShowLockPIN(val mode: LockMode, val triggerFingerprint: Boolean) : SettingsEffect
}
