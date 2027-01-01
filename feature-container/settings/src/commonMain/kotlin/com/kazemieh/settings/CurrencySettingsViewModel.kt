package com.kazemieh.settings

import kotlin.math.roundToLong
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.domain.repository.AssetRepository
import com.kazemieh.domain.usecase.PreferenceUseCases
import com.kazemieh.money.Currency
import com.kazemieh.money.CurrencyProvider
import com.kazemieh.designsystem.component.model.UiText
import com.kazemieh.preferences.FinTrackPreferences.Companion.PREF_CURRENCY
import com.kazemieh.preferences.FinTrackPreferences.Companion.PREF_CUSTOM_CURRENCIES
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.currency_error_conversion_failed
import fintrack.core.designsystem.generated.resources.currency_error_invalid_rate
import fintrack.core.designsystem.generated.resources.currency_error_rate_fetch_failed
import fintrack.core.designsystem.generated.resources.currency_error_rate_not_found
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class CurrencySettingsViewModel(
    private val analytics: com.kazemieh.common.analytics.AnalyticsService,
    private val preferenceUseCases: PreferenceUseCases,
    private val currencyRepository: com.kazemieh.domain.repository.CurrencyRepository,
    private val ledger: com.kazemieh.domain.repository.TransactionRepository,
    private val assetRepository: AssetRepository
) : ViewModel() {

    private val _state = MutableStateFlow(CurrencySettingsState())
    val state: StateFlow<CurrencySettingsState> = _state

    private val _effect = Channel<CurrencySettingsEffect>()
    val effect = _effect.receiveAsFlow()

    init {
        loadSettings()
        viewModelScope.launch {
            ledger.observeSources().collect { sources ->
                val balances = sources.filter { it.currencyCode == Currency.TOMAN.code }.map { it.balance }
                val converted = runCatching { balances.fold(0L) { sum, amount ->
                    val next = sum + amount
                    require((sum xor next) and (amount xor next) >= 0)
                    require(amount in Long.MIN_VALUE / 10..Long.MAX_VALUE / 10)
                    next
                }.takeIf { it in Long.MIN_VALUE / 10..Long.MAX_VALUE / 10 } }.getOrNull()
                _state.update { it.copy(tomanBalance = converted) }
            }
        }
        loadCustomCurrencies()
        _state.update { it.copy(
            fiatCurrencies = CurrencyProvider.fiatCurrencies,
            cryptoCurrencies = CurrencyProvider.cryptocurrencies,
            isLoading = false
        ) }
    }

    private fun loadCustomCurrencies() {
        val customJson = preferenceUseCases.getStringPreference(PREF_CUSTOM_CURRENCIES, "")
        val custom = if (customJson.isNotEmpty()) {
            try {
                Json.decodeFromString<List<Currency>>(customJson)
            } catch (e: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }
        CurrencyProvider.setCustomCurrencies(custom)
        _state.update { it.copy(customCurrencies = custom) }
    }

    private fun loadSettings() {
        val currencyJson = preferenceUseCases.getStringPreference(PREF_CURRENCY, "")
        val selectedCurrency = if (currencyJson.isNotEmpty()) {
            try {
                Json.decodeFromString<Currency>(currencyJson)
            } catch (e: Exception) {
                Currency.TOMAN
            }
        } else Currency.TOMAN
        
        _state.update { it.copy(selectedCurrency = selectedCurrency) }
    }

    fun onIntent(intent: CurrencySettingsIntent) {
        when (intent) {
            is CurrencySettingsIntent.AddCustomCurrency -> {
                val currency = intent.currency
                val current = _state.value.customCurrencies
                if (currency.code.length !in 3..8 || currency.code.any { it !in 'A'..'Z' } ||
                    currency.displayName.isBlank() || currency.symbol.isBlank() ||
                    (CurrencyProvider.allCurrencies + current).any { it.code == currency.code }
                ) return
                val updated = current + currency
                preferenceUseCases.setStringPreference(PREF_CUSTOM_CURRENCIES, Json.encodeToString(updated))
                CurrencyProvider.setCustomCurrencies(updated)
                _state.update { it.copy(customCurrencies = updated) }
            }
            is CurrencySettingsIntent.SelectCurrency -> {
                _state.update { state ->
                    val rate = when (state.selectedCurrency.code to intent.currency.code) {
                        "IRT" to "IRR" -> "10"
                        "IRR" to "IRT" -> "0.1"
                        else -> "1.0"
                    }
                    state.copy(pendingCurrency = intent.currency, showConfirmSheet = true, conversionRate = rate)
                }
            }
            is CurrencySettingsIntent.UpdateSearchQuery -> {
                _state.update { it.copy(searchQuery = intent.query) }
            }
            CurrencySettingsIntent.ConfirmSelection -> {
                _state.update { it.copy(showConfirmSheet = true) }
            }
            CurrencySettingsIntent.DismissDialogs -> {
                _state.update { it.copy(showConfirmSheet = false, showRateSheet = false, rateError = null) }
            }
            is CurrencySettingsIntent.SubmitConfirmDialog -> {
                if (intent.updateOld) {
                    _state.update { it.copy(showConfirmSheet = false, showRateSheet = true) }
                } else {
                    applyNewCurrencyWithoutConversion()
                }
            }
            is CurrencySettingsIntent.UpdateRate -> {
                _state.update { it.copy(conversionRate = intent.rateStr, rateError = null) }
            }
            CurrencySettingsIntent.FetchRateFromServer -> fetchRateFromServer()
            CurrencySettingsIntent.ConfirmRateDialog -> confirmAndConvert()
        }
    }

    private fun applyNewCurrencyWithoutConversion() {
        _state.value.pendingCurrency?.let { newCurrency ->
            val json = Json.encodeToString(newCurrency)
            preferenceUseCases.setStringPreference(PREF_CURRENCY, json)
            _state.update {
                it.copy(selectedCurrency = newCurrency, pendingCurrency = null, showConfirmSheet = false, showRateSheet = false)
            }
            viewModelScope.launch { _effect.send(CurrencySettingsEffect.CurrencyChanged) }
        }
    }

    private fun fetchRateFromServer() {
        val oldCurrency = _state.value.selectedCurrency
        val newCurrency = _state.value.pendingCurrency ?: return
        viewModelScope.launch {
            _state.update { it.copy(isFetchingRate = true, rateError = null) }
            try {
                val rates = assetRepository.syncRates()
                if (rates.isEmpty()) {
                    _state.update {
                        it.copy(
                            isFetchingRate = false,
                            rateError = UiText.StringResourceText(Res.string.currency_error_rate_fetch_failed)
                        )
                    }
                    return@launch
                }
                val oldPrice = findPriceInToman(oldCurrency.code, rates)
                val newPrice = findPriceInToman(newCurrency.code, rates)
                if (oldPrice == null || newPrice == null) {
                    val missing = if (oldPrice == null) oldCurrency.code else newCurrency.code
                    _state.update {
                        it.copy(
                            isFetchingRate = false,
                            rateError = UiText.StringResourceText(
                                Res.string.currency_error_rate_not_found,
                                listOf(missing)
                            )
                        )
                    }
                    return@launch
                }
                val rate = oldPrice.toDouble() / newPrice.toDouble()
                _state.update { it.copy(conversionRate = formatConversionRate(rate), isFetchingRate = false, rateError = null) }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isFetchingRate = false,
                        rateError = UiText.StringResourceText(
                            Res.string.currency_error_rate_fetch_failed
                        )
                    )
                }
            }
        }
    }

    private fun findPriceInToman(currencyCode: String, rates: List<com.kazemieh.common.model.AssetRate>): Double? {
        val code = currencyCode.lowercase()
        if (code == "irt") return 1.0
        if (code == "irr") return 0.1
        return rates.find { it.code.lowercase() == code }?.price?.toDouble()
    }

    private fun confirmAndConvert() {
        val current = _state.value
        if (current.isConverting) return
        val rate = current.conversionRate.toDoubleOrNull()
        if (rate == null || !rate.isFinite() || rate <= 0) {
            _state.update {
                it.copy(rateError = UiText.StringResourceText(Res.string.currency_error_invalid_rate))
            }
            return
        }
        val newCurrency = current.pendingCurrency ?: return
        val oldCurrency = current.selectedCurrency
        _state.update { it.copy(isConverting = true) }
        viewModelScope.launch {
            try {
                currencyRepository.batchConvertCurrency(rate, oldCurrency.code, newCurrency.code)
                val json = Json.encodeToString(newCurrency)
                preferenceUseCases.setStringPreference(PREF_CURRENCY, json)
                _state.update {
                    it.copy(selectedCurrency = newCurrency, pendingCurrency = null, showConfirmSheet = false, showRateSheet = false, isConverting = false)
                }
                _effect.send(CurrencySettingsEffect.CurrencyChanged)
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isConverting = false,
                        rateError = UiText.StringResourceText(Res.string.currency_error_conversion_failed)
                    )
                }
            }
        }
    }


}

data class CurrencySettingsState(
    val selectedCurrency: Currency = Currency.TOMAN,
    val tomanBalance: Long? = null,
    val pendingCurrency: Currency? = null,
    val showConfirmSheet: Boolean = false,
    val showRateSheet: Boolean = false,
    val conversionRate: String = "1.0",
    val searchQuery: String = "",
    val fiatCurrencies: List<Currency> = emptyList(),
    val cryptoCurrencies: List<Currency> = emptyList(),
    val customCurrencies: List<Currency> = emptyList(),
    val isConverting: Boolean = false,
    val isFetchingRate: Boolean = false,
    val rateError: UiText? = null,
    val isLoading: Boolean = true
)

sealed interface CurrencySettingsIntent {
    data class AddCustomCurrency(val currency: Currency) : CurrencySettingsIntent
    data class SelectCurrency(val currency: Currency) : CurrencySettingsIntent
    data class UpdateSearchQuery(val query: String) : CurrencySettingsIntent
    object ConfirmSelection : CurrencySettingsIntent
    data class SubmitConfirmDialog(val updateOld: Boolean) : CurrencySettingsIntent
    data class UpdateRate(val rateStr: String) : CurrencySettingsIntent
    object FetchRateFromServer : CurrencySettingsIntent
    object ConfirmRateDialog : CurrencySettingsIntent
    object DismissDialogs : CurrencySettingsIntent
}

sealed interface CurrencySettingsEffect {
    object CurrencyChanged : CurrencySettingsEffect
}

// This value is parsed back by toDoubleOrNull, so its separator must be locale independent.
internal fun formatConversionRate(rate: Double): String {
    val scaled = rate * 1_000_000
    if (!scaled.isFinite() || scaled >= Long.MAX_VALUE || rate < 0) return rate.toString()
    val rounded = scaled.roundToLong()
    return (rounded / 1_000_000).toString() + "." + (rounded % 1_000_000).toString().padStart(6, '0')
}
