package com.kazemieh.utilities.ui.converter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.analytics.RefreshTrigger
import com.kazemieh.common.model.AssetRate
import com.kazemieh.common.model.AssetType
import com.kazemieh.domain.repository.AssetRepository
import com.kazemieh.domain.usecase.PreferenceUseCases
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.currency_toman
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

class CurrencyConverterViewModel(
    private val analytics: com.kazemieh.common.analytics.AnalyticsService,
    private val assetRepository: AssetRepository,
    private val preferences: PreferenceUseCases
) : ViewModel() {

    private val favoriteKey = "currency_converter_pairs"
    private val favoriteCodes = preferences.getStringPreference(favoriteKey, "usd:irt,eur:irt,btc:usd")
        .split(',').filter { it.isNotBlank() }.toMutableSet()

    private fun favorites(rates: List<AssetRate>): List<FavoritePair> {
        val byCode = rates.associateBy { it.code }
        return favoriteCodes.mapNotNull { key ->
            val from = byCode[key.substringBefore(':')] ?: return@mapNotNull null
            val to = byCode[key.substringAfter(':')] ?: return@mapNotNull null
            FavoritePair(from.code, to.code, from.name, to.name, 0.0)
        }
    }

    private val _state = MutableStateFlow(CurrencyConverterState())
    val state = _state.asStateFlow()
    private var hasTrackedAmountInput = false
    private var hasTrackedCalculation = false

    init {
        analytics.track(com.kazemieh.common.analytics.ProductEvent.CurrencyConverterUsed)
        analytics.track(com.kazemieh.common.analytics.ProductEvent.FeatureOpened("currency_converter"))
        loadRates(RefreshTrigger.INITIAL)
    }

    private fun loadRates(trigger: RefreshTrigger) {
        if (_state.value.isLoading) return
        _state.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            analytics.track(com.kazemieh.common.analytics.ProductEvent.CurrencyRatesRefreshRequested(trigger))
            try {
                if (_state.value.availableRates.isEmpty()) {
                    applyRates(assetRepository.observeRates().first())
                }
                val rates = assetRepository.syncRates()
                if (rates.isNotEmpty()) {
                    applyRates(rates)
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.CurrencyRatesRefreshCompleted(rates.size, trigger))
                } else {
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.CurrencyRatesRefreshFailed(trigger))
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                analytics.track(com.kazemieh.common.analytics.ProductEvent.CurrencyRatesRefreshFailed(trigger))
            } finally {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    private suspend fun applyRates(quotes: List<AssetRate>) {
        val rates = if (quotes.any { it.code == "irt" }) quotes else {
            listOf(AssetRate(AssetType.FX, "irt", getString(Res.string.currency_toman), 1, Clock.System.now())) + quotes
        }
        _state.update { current ->
            current.copy(
                availableRates = rates,
                fromRate = rates.firstOrNull { it.code == current.fromRate?.code && (it.code != "irt" || current.availableRates.size > 1) }
                    ?: rates.firstOrNull { it.code == "usd" } ?: quotes.firstOrNull() ?: rates.firstOrNull(),
                toRate = rates.firstOrNull { it.code == current.toRate?.code }
                    ?: rates.firstOrNull { it.code == "irt" } ?: rates.lastOrNull(),
                favoritePairs = favorites(rates)
            )
        }
        calculate()
    }

    fun onIntent(intent: CurrencyConverterIntent) {
        when (intent) {
            CurrencyConverterIntent.ToggleFavorite -> {
                val from = state.value.fromRate ?: return
                val to = state.value.toRate ?: return
                if (from.code == to.code) return
                val key = "${from.code}:${to.code}"
                if (!favoriteCodes.add(key)) favoriteCodes.remove(key)
                preferences.setStringPreference(favoriteKey, favoriteCodes.joinToString(","))
                _state.update { it.copy(favoritePairs = favorites(it.availableRates)) }
            }
            is CurrencyConverterIntent.InputAmount -> {
                if (!hasTrackedAmountInput && intent.amount.toDoubleOrNull()?.let { it > 0.0 } == true) {
                    hasTrackedAmountInput = true
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.CurrencyConverterInputStarted)
                }
                _state.update { it.copy(amount = intent.amount) }
                calculate()
            }
            is CurrencyConverterIntent.OpenPicker -> analytics.track(
                com.kazemieh.common.analytics.ProductEvent.CurrencyPickerOpened(intent.side)
            )
            is CurrencyConverterIntent.SelectFromRate -> {
                _state.update { it.copy(fromRate = intent.rate) }
                analytics.track(com.kazemieh.common.analytics.ProductEvent.CurrencyPairSelected("from", intent.rate.code))
                calculate()
            }
            is CurrencyConverterIntent.SelectToRate -> {
                _state.update { it.copy(toRate = intent.rate) }
                analytics.track(com.kazemieh.common.analytics.ProductEvent.CurrencyPairSelected("to", intent.rate.code))
                calculate()
            }
            CurrencyConverterIntent.SwapRates -> {
                _state.update { it.copy(fromRate = it.toRate, toRate = it.fromRate) }
                analytics.track(com.kazemieh.common.analytics.ProductEvent.CurrencyPairSwapped)
                calculate()
            }
            CurrencyConverterIntent.RefreshRates -> loadRates(RefreshTrigger.MANUAL)
            is CurrencyConverterIntent.SelectFavoritePair -> {
                val from = _state.value.availableRates.find { it.code == intent.pair.fromCode }
                val to = _state.value.availableRates.find { it.code == intent.pair.toCode }
                if (from != null && to != null) {
                    _state.update { it.copy(fromRate = from, toRate = to) }
                    analytics.track(
                        com.kazemieh.common.analytics.ProductEvent.CurrencyFavoritePairSelected(
                            intent.pair.fromCode,
                            intent.pair.toCode
                        )
                    )
                    calculate()
                }
            }
        }
    }

    private fun calculate() {
        val amount = _state.value.amount.toDoubleOrNull() ?: 0.0
        val fromRate = _state.value.fromRate?.price ?: 1L
        val toRate = _state.value.toRate?.price ?: 1L
        
        // Each market quote is normalized to toman before conversion.
        val result = if (toRate != 0L) (amount * fromRate) / toRate else 0.0
        _state.update { it.copy(result = result) }
        val fromCode = _state.value.fromRate?.code
        val toCode = _state.value.toRate?.code
        if (!hasTrackedCalculation && amount > 0.0 && fromCode != null && toCode != null) {
            hasTrackedCalculation = true
            analytics.track(
                com.kazemieh.common.analytics.ProductEvent.CurrencyConversionCalculated(fromCode, toCode)
            )
        }
    }
}
