package com.kazemieh.utilities.ui.fx

import com.kazemieh.common.model.AssetRate
import com.kazemieh.common.model.AssetType
import com.kazemieh.common.model.MarketRateHistory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

class RateWindowTest {
    private val last = Instant.fromEpochMilliseconds(1_800_000_000_000L)
    private val rate = AssetRate(AssetType.FX, "usd", "USD", 40L, last)

    @Test
    fun rangeIsAnchoredToLastQuoteAndOnlyIncludesMatchingMarket() {
        val history = listOf(
            MarketRateHistory("usd", 30L, last - 1.days),
            MarketRateHistory("eur", 100L, last - 2.days),
            MarketRateHistory("usd", 20L, last - 7.days),
            MarketRateHistory("usd", 10L, last - 8.days),
            MarketRateHistory("usd", 99L, last),
            MarketRateHistory("usd", 50L, last + 1.days)
        )
        assertEquals(listOf(20L, 30L, 40L), rate.quotesInWindow(history, 7).map { it.price })
        assertEquals(listOf(30L, 40L), rate.quotesInWindow(history, 1).map { it.price })
        assertEquals(listOf(10L, 20L, 30L, 40L), rate.quotesInWindow(history, 30).map { it.price })
    }

    @Test
    fun missingHistoryPreservesOnlyTheActualLatestRate() {
        assertEquals(listOf(MarketRateHistory("usd", 40L, last)), rate.quotesInWindow(emptyList(), 365))
    }
}
