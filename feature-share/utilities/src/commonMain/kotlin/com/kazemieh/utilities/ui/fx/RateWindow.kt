package com.kazemieh.utilities.ui.fx

import com.kazemieh.common.model.AssetRate
import com.kazemieh.common.model.MarketRateHistory
import kotlin.time.Duration.Companion.days

/** Rolling window anchored to the last received quote, including offline use. */
internal fun AssetRate.quotesInWindow(history: List<MarketRateHistory>, days: Int): List<MarketRateHistory> {
    val start = lastUpdate - days.days
    val previous = history.filter { it.code == code && it.date >= start && it.date < lastUpdate }
        .sortedBy { it.date }
    return previous + MarketRateHistory(code, price, lastUpdate)
}
