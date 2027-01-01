package com.kazemieh.utilities.ui.fx

import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.analytics.RefreshTrigger
import com.kazemieh.domain.repository.AssetRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class FxRatesViewModel(
    private val analytics: com.kazemieh.common.analytics.AnalyticsService,
    private val assetRepository: AssetRepository
) : ViewModel() {

    private val _state = MutableStateFlow(FxRatesState())
    val state = _state.asStateFlow()

    private val _effect = Channel<FxRatesEffect>(Channel.CONFLATED)
    val effect = _effect.receiveAsFlow()

    private var historyJob: Job? = null

    init {
        analytics.track(com.kazemieh.common.analytics.ProductEvent.FeatureOpened("fx_rates"))
        analytics.track(com.kazemieh.common.analytics.ProductEvent.FxRatesViewed)
        // The cached rates are the source of truth for what's on screen, so a failed live refresh
        // never blanks the list — the last successful snapshot stays visible.
        combine(assetRepository.observeRates(), assetRepository.observePreviousRates()) { cached, previous ->
            _state.update { current ->
                current.copy(
                    rates = cached,
                    previousRates = previous,
                    selectedRate = current.selectedRate?.let { selected ->
                        cached.firstOrNull { it.code == selected.code } ?: selected
                    },
                    lastUpdate = cached.maxOfOrNull { it.lastUpdate }
                )
            }
        }
            .launchIn(viewModelScope)
        onIntent(FxRatesIntent.RefreshRates(RefreshTrigger.INITIAL))
    }

    fun onIntent(intent: FxRatesIntent) {
        when (intent) {
            is FxRatesIntent.RefreshRates -> refresh(intent.trigger)
            is FxRatesIntent.Search -> _state.update { it.copy(query = intent.query) }
            is FxRatesIntent.SelectTab -> {
                _state.update { it.copy(selectedTab = intent.type) }
                analytics.track(com.kazemieh.common.analytics.ProductEvent.FxRatesTabSelected(intent.type.name))
            }
            is FxRatesIntent.SelectRate -> selectRate(intent.rate)
            is FxRatesIntent.AddRateAsAsset -> analytics.track(
                com.kazemieh.common.analytics.ProductEvent.FxRateAddAssetStarted(
                    intent.rate.type.name,
                    intent.rate.code
                )
            )
            FxRatesIntent.DismissRateDetails -> {
                historyJob?.cancel()
                _state.update { it.copy(selectedRate = null, selectedRateHistory = emptyList()) }
            }
        }
    }

    private fun selectRate(rate: com.kazemieh.common.model.AssetRate) {
        analytics.track(
            com.kazemieh.common.analytics.ProductEvent.FxRateDetailsViewed(
                rate.type.name,
                rate.code
            )
        )
        historyJob?.cancel()
        _state.update { it.copy(selectedRate = rate, selectedRateHistory = emptyList()) }
        historyJob = assetRepository.observeRateHistory(rate.code)
            .onEach { history ->
                _state.update { current ->
                    if (current.selectedRate?.code == rate.code) current.copy(selectedRateHistory = history) else current
                }
            }
            .launchIn(viewModelScope)
    }

    private fun refresh(trigger: RefreshTrigger) {
        if (_state.value.isLoading) return
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            analytics.track(com.kazemieh.common.analytics.ProductEvent.FxRatesRefreshRequested(trigger))
            try {
                // Providers stamp fresh quotes locally. The repository can also return
                // the previous snapshot when every provider is unreachable.
                val started = Clock.System.now()
                val rates = assetRepository.syncRates()
                if (rates.none { it.lastUpdate >= started }) {
                    val reason = if (rates.isEmpty()) "empty" else "stale"
                    _state.update { it.copy(error = reason) }
                    _effect.trySend(FxRatesEffect.ShowError(reason))
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.FxRatesRefreshFailed(trigger))
                } else {
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.FxRatesRefreshCompleted(rates.size, trigger))
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                val reason = e.message ?: "unavailable"
                _state.update { it.copy(error = reason) }
                _effect.trySend(FxRatesEffect.ShowError(reason))
                analytics.track(com.kazemieh.common.analytics.ProductEvent.FxRatesRefreshFailed(trigger))
            } finally {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }
}
