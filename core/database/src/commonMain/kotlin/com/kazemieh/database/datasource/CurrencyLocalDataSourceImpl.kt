package com.kazemieh.database.datasource

import com.kazemieh.data_contract.datasource.CurrencyLocalDataSource
import com.kazemieh.database.FinTrackDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import app.cash.sqldelight.async.coroutines.awaitAsList
import com.kazemieh.common.model.GroupBill
import kotlinx.serialization.json.Json

class CurrencyLocalDataSourceImpl(
    private val db: FinTrackDatabase
) : CurrencyLocalDataSource {
    override suspend fun batchConvertCurrency(rate: Double, oldCurrencyCode: String, newCurrencyCode: String) = withContext(Dispatchers.Default) {
        val now = Clock.System.now().toEpochMilliseconds()
        db.transaction {
            db.groupBillQueries.allBills().awaitAsList().forEach { payload ->
                val bill = Json.decodeFromString<GroupBill>(payload)
                if (bill.currency == oldCurrencyCode) {
                    require(rate.isFinite() && rate > 0 && bill.total * rate < Long.MAX_VALUE.toDouble())
                    val updated = bill.copy(currency = newCurrencyCode, updatedAt = now,
                        shares = bill.shares.map { (it * rate).toLong() })
                    db.groupBillQueries.updateBill(Json.encodeToString(updated), now, updated.transactionId, updated.id)
                }
            }
            db.transactionQueries.batchConvertAmounts(rate, newCurrencyCode, now, oldCurrencyCode)
            db.sourceQueries.batchConvertBalances(rate, newCurrencyCode, now, oldCurrencyCode)
            db.budgetQueries.batchConvertAmounts(rate, newCurrencyCode, now, oldCurrencyCode)
            db.checkQueries.batchConvertAmounts(rate, newCurrencyCode, now, oldCurrencyCode)
            db.debtQueries.batchConvertAmounts(rate, newCurrencyCode, now, oldCurrencyCode)
            db.fixedExpenseQueries.batchConvertAmounts(rate, newCurrencyCode, now, oldCurrencyCode)
            db.goalQueries.batchConvertAmounts(rate, newCurrencyCode, now, oldCurrencyCode)
            db.installmentQueries.batchConvertAmounts(rate, newCurrencyCode, now, oldCurrencyCode)
            db.shoppingQueries.batchConvertAmounts(rate, newCurrencyCode, now, oldCurrencyCode)
        }
    }
}
