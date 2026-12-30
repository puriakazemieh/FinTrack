package com.kazemieh.onboarding.ui

import com.kazemieh.designsystem.ThemeMode
import com.kazemieh.designsystem.AppTheme
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.domain.usecase.PreferenceUseCases
import com.kazemieh.domain.usecase.SeedDataUseCase
import com.kazemieh.preferences.FinTrackPreferences
import com.kazemieh.notifications.ui.PermissionSnapshot
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

import com.kazemieh.common.model.Source
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.getString

class OnboardingViewModel(
    private val analytics: com.kazemieh.common.analytics.AnalyticsService,
    private val crashReporter: com.kazemieh.common.analytics.CrashReporter,
    private val seedDataUseCase: SeedDataUseCase,
    private val preferenceUseCases: PreferenceUseCases
) : ViewModel() {

    private val _state = MutableStateFlow(OnboardingState(
        selectedLanguage = preferenceUseCases.getStringPreference(
            FinTrackPreferences.PREF_LANGUAGE,
            com.kazemieh.designsystem.AppLanguage.PERSIAN.languageTag
        ),
        selectedTheme = AppTheme.fromPreference(
            preferenceUseCases.getStringPreference(FinTrackPreferences.PREF_THEME, AppTheme.PLAIN_LIGHT.name)
        ).name,
        themeMode = preferenceUseCases.getStringPreference(
            FinTrackPreferences.PREF_THEME_MODE, ThemeMode.MANUAL.name
        ).let { name -> ThemeMode.entries.find { it.name == name } ?: ThemeMode.MANUAL },
        selectedAccent = preferenceUseCases.getStringPreference(FinTrackPreferences.PREF_ACCENT, "Default"),
        selectedCurrency = preferenceUseCases.getStringPreference(FinTrackPreferences.PREF_CURRENCY, "IRT"),
        smsReadingEnabled = preferenceUseCases.getBooleanPreference(FinTrackPreferences.PREF_SMS_READING_ENABLED, true),
        biometricEnabled = preferenceUseCases.getBooleanPreference(FinTrackPreferences.PREF_BIOMETRIC_ENABLED, false)
    ))
    val state = _state.asStateFlow()

    private val _effect = Channel<OnboardingEffect>()
    val effect = _effect.receiveAsFlow()

    init {
        analytics.track(com.kazemieh.common.analytics.ProductEvent.OnboardingStarted)
    }

    fun onIntent(intent: OnboardingIntent) {
        when (intent) {
            OnboardingIntent.NextStep -> {
                analytics.track(com.kazemieh.common.analytics.ProductEvent.FeatureActionCompleted("onboarding_step_completed"))
                if (_state.value.currentStep < 5) {
                    _state.update { it.copy(currentStep = it.currentStep + 1) }
                } else {
                    finishOnboarding()
                }
            }
            OnboardingIntent.PreviousStep -> {
                if (_state.value.currentStep > 1) {
                    _state.update { it.copy(currentStep = it.currentStep - 1) }
                }
            }
            is OnboardingIntent.UpdateSourceDetails -> {
                val cleanBalance = normalizeDigits(intent.balance)
                _state.update { it.copy(sourceName = intent.name, sourceBalance = cleanBalance) }
            }
            is OnboardingIntent.SelectCurrency -> {
                _state.update { it.copy(selectedCurrency = intent.currencyCode) }
                preferenceUseCases.setStringPreference(
                    FinTrackPreferences.PREF_CURRENCY,
                    intent.currencyCode
                )
            }
            is OnboardingIntent.UpdateSecurityDetails -> {
                _state.update { it.copy(securityQuestion = intent.question, securityAnswer = intent.answer) }
            }
            OnboardingIntent.Skip -> finishOnboarding(useDefault = true)
            OnboardingIntent.Finish -> finishOnboarding()
            is OnboardingIntent.SetSmsReading -> {
                _state.update { it.copy(smsReadingEnabled = intent.enabled) }
                preferenceUseCases.setBooleanPreference(
                    FinTrackPreferences.PREF_SMS_READING_ENABLED,
                    intent.enabled
                )
            }
            is OnboardingIntent.SmsPermissionResult -> {
                _state.update { it.copy(smsPermissionGranted = intent.granted) }
                onIntent(OnboardingIntent.SetSmsReading(intent.granted))
                analytics.track(com.kazemieh.common.analytics.ProductEvent.SmsPermissionResult(intent.granted))
            }
            is OnboardingIntent.PermissionsObserved -> {
                _state.update { current -> current.copy(
                    smsPermissionGranted = intent.snapshot.smsGranted ?: current.smsPermissionGranted,
                    notificationsGranted = intent.snapshot.notificationsGranted ?: current.notificationsGranted
                ) }
            }
            is OnboardingIntent.SelectLanguage -> {
                _state.update { it.copy(selectedLanguage = intent.languageTag) }
                preferenceUseCases.setStringPreference(
                    FinTrackPreferences.PREF_LANGUAGE,
                    intent.languageTag
                )
            }
            OnboardingIntent.FollowSystem -> {
                _state.update { it.copy(themeMode = ThemeMode.SYSTEM) }
                preferenceUseCases.setStringPreference(FinTrackPreferences.PREF_THEME_MODE, ThemeMode.SYSTEM.name)
            }
            is OnboardingIntent.SelectTheme -> {
                _state.update { it.copy(selectedTheme = intent.theme, themeMode = ThemeMode.MANUAL) }
                preferenceUseCases.setStringPreference(
                    FinTrackPreferences.PREF_THEME_MODE,
                    ThemeMode.MANUAL.name
                )
                preferenceUseCases.setStringPreference(
                    FinTrackPreferences.PREF_THEME,
                    intent.theme
                )
                analytics.track(com.kazemieh.common.analytics.ProductEvent.ThemeChanged(intent.theme))
            }
            is OnboardingIntent.SelectAccent -> {
                _state.update { it.copy(selectedAccent = intent.accent) }
                preferenceUseCases.setStringPreference(
                    FinTrackPreferences.PREF_ACCENT,
                    intent.accent
                )
                analytics.track(com.kazemieh.common.analytics.ProductEvent.FeatureActionCompleted("onboarding_accent_selected"))
            }
            is OnboardingIntent.NotificationPermissionResult -> {
                _state.update { it.copy(notificationsGranted = intent.granted) }
                analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationPermissionResult(intent.granted))
            }
            OnboardingIntent.NotificationPermissionRequested -> {
                analytics.track(com.kazemieh.common.analytics.ProductEvent.NotificationPermissionRequested)
            }
            is OnboardingIntent.SetBiometricEnabled -> {
                _state.update { it.copy(biometricEnabled = intent.enabled) }
                preferenceUseCases.setBooleanPreference(
                    FinTrackPreferences.PREF_BIOMETRIC_ENABLED,
                    intent.enabled
                )
                analytics.track(
                    if (intent.enabled) com.kazemieh.common.analytics.ProductEvent.AuthBiometricEnabled
                    else com.kazemieh.common.analytics.ProductEvent.AuthBiometricDisabled
                )
            }
        }
    }

    private fun finishOnboarding(useDefault: Boolean = false) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            try {
                // Save theme preference
                preferenceUseCases.setStringPreference(
                    FinTrackPreferences.PREF_THEME,
                    _state.value.selectedTheme
                )
                preferenceUseCases.setStringPreference(
                    FinTrackPreferences.PREF_ACCENT,
                    _state.value.selectedAccent
                )
                preferenceUseCases.setStringPreference(
                    FinTrackPreferences.PREF_CURRENCY,
                    _state.value.selectedCurrency
                )

                val balanceValue = normalizeDigits(_state.value.sourceBalance).toLongOrNull() ?: 0L
                val customSource = if (useDefault || (_state.value.sourceName.isBlank() && balanceValue == 0L)) {
                    null
                } else {
                    val effectiveName = _state.value.sourceName.trim().ifBlank {
                        getString(Res.string.seed_source_cash)
                    }
                    Source(
                        name = effectiveName,
                        balance = balanceValue,
                        currencyCode = _state.value.selectedCurrency,
                        colorId = 34,
                        iconId = 22
                    )
                }
                val localizedNames = mapOf(
                    "source_cash" to getString(Res.string.seed_source_cash),
                    "source_cash_desc" to getString(Res.string.seed_source_cash_desc),
                    "cat_salary" to getString(Res.string.seed_cat_salary),
                    "cat_bonus" to getString(Res.string.seed_cat_bonus),
                    "cat_interest" to getString(Res.string.seed_cat_interest),
                    "cat_gift" to getString(Res.string.seed_cat_gift),
                    "cat_other_income" to getString(Res.string.seed_cat_other_income),
                    "cat_food" to getString(Res.string.seed_cat_food),
                    "cat_transport" to getString(Res.string.seed_cat_transport),
                    "cat_rent" to getString(Res.string.seed_cat_rent),
                    "cat_bills" to getString(Res.string.seed_cat_bills),
                    "cat_shopping" to getString(Res.string.seed_cat_shopping),
                    "cat_health" to getString(Res.string.seed_cat_health),
                    "cat_education" to getString(Res.string.seed_cat_education),
                    "cat_entertainment" to getString(Res.string.seed_cat_entertainment),
                    "cat_other_expense" to getString(Res.string.seed_cat_other_expense),
                    "cat_transfer" to getString(Res.string.seed_cat_transfer),
                    "tag_work" to getString(Res.string.seed_tag_work),
                    "tag_work_desc" to getString(Res.string.seed_tag_work_desc),
                    "tag_fun" to getString(Res.string.seed_tag_fun),
                    "tag_fun_desc" to getString(Res.string.seed_tag_fun_desc),
                    "tag_shopping" to getString(Res.string.seed_tag_shopping),
                    "tag_shopping_desc" to getString(Res.string.seed_tag_shopping_desc),
                    "tag_food" to getString(Res.string.seed_tag_food),
                    "tag_food_desc" to getString(Res.string.seed_tag_food_desc),
                    "tag_travel" to getString(Res.string.seed_tag_travel),
                    "tag_travel_desc" to getString(Res.string.seed_tag_travel_desc),
                    "tag_health" to getString(Res.string.seed_tag_health),
                    "tag_health_desc" to getString(Res.string.seed_tag_health_desc),
                    "tag_education" to getString(Res.string.seed_tag_education),
                    "tag_education_desc" to getString(Res.string.seed_tag_education_desc),
                    "tag_investment" to getString(Res.string.seed_tag_investment),
                    "tag_investment_desc" to getString(Res.string.seed_tag_investment_desc),
                    "tag_transport" to getString(Res.string.seed_tag_transport),
                    "tag_transport_desc" to getString(Res.string.seed_tag_transport_desc),
                    "tag_gift" to getString(Res.string.seed_tag_gift),
                    "tag_gift_desc" to getString(Res.string.seed_tag_gift_desc),
                )
                seedDataUseCase(
                    customSource = customSource,
                    securityQuestion = _state.value.securityQuestion,
                    securityAnswer = _state.value.securityAnswer,
                    localizedNames = localizedNames
                )
                analytics.track(com.kazemieh.common.analytics.ProductEvent.OnboardingCompleted)
                _effect.send(OnboardingEffect.NavigateToDashboard)
            } catch (e: Exception) {
                crashReporter.recordException(e, "onboarding_seed_failed")
                analytics.track(com.kazemieh.common.analytics.ProductEvent.FeatureActionFailed("onboarding", "seed_failed"))
                _effect.send(OnboardingEffect.ShowError(e.message ?: "Unknown Error"))
            } finally {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }
}

data class OnboardingState(
    val currentStep: Int = 1,
    val isLoading: Boolean = false,
    val sourceName: String = "",
    val sourceBalance: String = "",
    val securityQuestion: String = "",
    val securityAnswer: String = "",
    val selectedLanguage: String = com.kazemieh.designsystem.AppLanguage.PERSIAN.languageTag,
    val themeMode: ThemeMode = ThemeMode.MANUAL,
    val selectedTheme: String = AppTheme.PLAIN_LIGHT.name,
    val selectedAccent: String = "Default",
    val selectedCurrency: String = "IRT",
    val smsReadingEnabled: Boolean = true,
    val smsPermissionGranted: Boolean = false,
    val notificationsGranted: Boolean = false,
    val biometricEnabled: Boolean = false
)

sealed interface OnboardingIntent {
    data object NextStep : OnboardingIntent
    data object PreviousStep : OnboardingIntent
    data object Skip : OnboardingIntent
    data object Finish : OnboardingIntent
    data class UpdateSourceDetails(val name: String, val balance: String) : OnboardingIntent
    data class SelectCurrency(val currencyCode: String) : OnboardingIntent
    data class UpdateSecurityDetails(val question: String, val answer: String) : OnboardingIntent
    data class SetSmsReading(val enabled: Boolean) : OnboardingIntent
    data class SmsPermissionResult(val granted: Boolean) : OnboardingIntent
    data class PermissionsObserved(val snapshot: PermissionSnapshot) : OnboardingIntent
    data object NotificationPermissionRequested : OnboardingIntent
    data class NotificationPermissionResult(val granted: Boolean) : OnboardingIntent
    data class SetBiometricEnabled(val enabled: Boolean) : OnboardingIntent
    data class SelectLanguage(val languageTag: String) : OnboardingIntent
    data object FollowSystem : OnboardingIntent
    data class SelectTheme(val theme: String) : OnboardingIntent
    data class SelectAccent(val accent: String) : OnboardingIntent
}

sealed interface OnboardingEffect {
    data object NavigateToDashboard : OnboardingEffect
    data class ShowError(val message: String) : OnboardingEffect
}

private fun normalizeDigits(input: String): String = buildString(input.length) {
    for (ch in input) {
        when (ch) {
            in '0'..'9' -> append(ch)
            in '۰'..'۹' -> append(('0'.code + (ch.code - '۰'.code)).toChar())
            in '٠'..'٩' -> append(('0'.code + (ch.code - '٠'.code)).toChar())
        }
    }
}
