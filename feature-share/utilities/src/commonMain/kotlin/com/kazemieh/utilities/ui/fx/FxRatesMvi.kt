package com.kazemieh.utilities.ui.fx

import com.kazemieh.common.model.AssetRate
import com.kazemieh.common.model.AssetType
import com.kazemieh.common.model.MarketRateHistory
import com.kazemieh.common.analytics.RefreshTrigger
import kotlin.time.Instant

data class FxRatesState(
    val rates: List<AssetRate> = emptyList(),
    val previousRates: Map<String, Long> = emptyMap(),
    val query: String = "",
    val selectedTab: AssetType = AssetType.FX,
    val isLoading: Boolean = false,
    val error: String? = null,
    val selectedRate: AssetRate? = null,
    val selectedRateHistory: List<MarketRateHistory> = emptyList(),
    /** Newest rate timestamp in [rates] — used to show "last updated" and flag stale data. */
    val lastUpdate: Instant? = null
)

sealed interface FxRatesIntent {
    data class RefreshRates(val trigger: RefreshTrigger) : FxRatesIntent
    data class Search(val query: String) : FxRatesIntent
    data class SelectTab(val type: AssetType) : FxRatesIntent
    data class SelectRate(val rate: AssetRate) : FxRatesIntent
    data class AddRateAsAsset(val rate: AssetRate) : FxRatesIntent
    data object DismissRateDetails : FxRatesIntent
}

sealed interface FxRatesEffect {
    data class ShowError(val message: String) : FxRatesEffect
}
