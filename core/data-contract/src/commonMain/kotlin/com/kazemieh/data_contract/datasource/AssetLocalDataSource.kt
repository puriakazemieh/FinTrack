package com.kazemieh.data_contract.datasource

import com.kazemieh.common.model.Asset
import com.kazemieh.common.model.AssetHistory
import com.kazemieh.common.model.AssetRate
import com.kazemieh.common.model.MarketRateHistory
import kotlinx.coroutines.flow.Flow

interface AssetLocalDataSource {
    fun observeAssets(): Flow<List<Asset>>
    suspend fun addAsset(asset: Asset): Long
    suspend fun updateAsset(asset: Asset)
    suspend fun deleteAsset(assetId: Long)
    suspend fun updateAssetPrice(assetId: Long, currentPrice: Long)
    fun observeAssetHistory(assetId: Long): Flow<List<AssetHistory>>

    /** Latest cached market rates, updated in place whenever a live fetch succeeds. */
    fun observeCachedRates(): Flow<List<AssetRate>>
    suspend fun getCachedRates(): List<AssetRate>
    suspend fun cacheRates(rates: List<AssetRate>)
    suspend fun deleteCachedRates(codes: List<String>)
    fun observePreviousRates(): Flow<Map<String, Long>>
    fun observeRateHistory(code: String): Flow<List<MarketRateHistory>>

    suspend fun getAllAssets(): List<Asset>
    suspend fun insertFullAsset(asset: Asset)
    suspend fun getAllAssetHistory(): List<AssetHistory>
    suspend fun insertFullAssetHistory(history: AssetHistory)
    suspend fun getModifiedAssets(): List<Asset>
    suspend fun markAssetAsSynced(id: Long)
    suspend fun physicallyDeleteAsset(id: Long)
}
