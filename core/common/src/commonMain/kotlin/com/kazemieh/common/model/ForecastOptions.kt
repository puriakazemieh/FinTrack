package com.kazemieh.common.model

import kotlinx.serialization.Serializable

const val FORECAST_KEY = "balance_forecast_v1"

@Serializable
data class ForecastOptions(
    val currency: String, val account: Long? = null, val days: Int = 0,
    val receipts: Boolean = false, val limit: String = "", val enabled: Boolean = false,
    val leadDays: Int = 2
)
