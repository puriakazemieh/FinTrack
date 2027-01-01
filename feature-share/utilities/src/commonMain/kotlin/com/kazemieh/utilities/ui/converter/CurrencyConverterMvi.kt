package com.kazemieh.utilities.ui.converter

import com.kazemieh.common.model.AssetRate

data class CurrencyConverterState(
    val amount: String = "0",
    val fromRate: AssetRate? = null,
    val toRate: AssetRate? = null,
    val availableRates: List<AssetRate> = emptyList(),
    val favoritePairs: List<FavoritePair> = emptyList(),
    val result: Double = 0.0,
    val isLoading: Boolean = false,
    val favoriteDraft: FavoritePairDraft? = null
)

data class FavoritePair(
    val fromCode: String,
    val toCode: String,
    val fromName: String,
    val toName: String,
    val available: Boolean
) {
    val key: String get() = "$fromCode:$toCode"
}

data class FavoritePairDraft(
    val fromCode: String?,
    val toCode: String?,
    val originalKey: String?
)

enum class ConverterSide { From, To }

sealed interface CurrencyConverterIntent {
    data object ToggleFavorite : CurrencyConverterIntent
    data class OpenFavoriteEditor(val pair: FavoritePair? = null) : CurrencyConverterIntent
    data class SetFavoriteCurrency(val side: ConverterSide, val code: String) : CurrencyConverterIntent
    data object SaveFavorite : CurrencyConverterIntent
    data object DismissFavoriteEditor : CurrencyConverterIntent
    data class RemoveFavorite(val key: String) : CurrencyConverterIntent
    data class InputAmount(val amount: String) : CurrencyConverterIntent
    data class OpenPicker(val side: String) : CurrencyConverterIntent
    data class SelectFavoritePair(val pair: FavoritePair) : CurrencyConverterIntent
    data class SelectFromRate(val rate: AssetRate) : CurrencyConverterIntent
    data class SelectToRate(val rate: AssetRate) : CurrencyConverterIntent
    data object SwapRates : CurrencyConverterIntent
    data object RefreshRates : CurrencyConverterIntent
}

sealed interface CurrencyConverterEffect {
    data class ShowError(val message: String) : CurrencyConverterEffect
}
