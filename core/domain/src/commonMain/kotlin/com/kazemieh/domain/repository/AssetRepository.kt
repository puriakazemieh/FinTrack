package com.kazemieh.domain.repository

import com.kazemieh.common.model.Asset
import com.kazemieh.common.model.AssetHistory
import com.kazemieh.common.model.AssetRate
import com.kazemieh.common.model.MarketRateHistory
import kotlinx.coroutines.flow.Flow

interface AssetRepository {
    fun observeAssets(): Flow<List<Asset>>
    suspend fun addAsset(asset: Asset): Long
    suspend fun updateAsset(asset: Asset)
    suspend fun deleteAsset(assetId: Long)

    /**
     * Fetches live market rates, persists them to the local cache on success, and applies them to
     * the user's assets. Each market returns its freshest available quote, including cached
     * quotes when only some providers are reachable.
     */
    suspend fun syncRates(): List<AssetRate>

    /** Last cached market rates, emitted immediately and on every successful [syncRates]. */
    fun observeRates(): Flow<List<AssetRate>>
    fun observePreviousRates(): Flow<Map<String, Long>>
    fun observeRateHistory(code: String): Flow<List<MarketRateHistory>>
    fun observeAssetHistory(assetId: Long): Flow<List<AssetHistory>>
}
