package com.kazemieh.domain.usecase

import com.kazemieh.common.model.*
import com.kazemieh.domain.repository.DebtRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*

data class RecordActivity(val amount: Long?, val incoming: Boolean)

private fun Iterable<Long>.safeTotal(): Long? {
    var sum = 0L
    for (amount in this) {
        if (amount < 0 || amount > Long.MAX_VALUE - sum) return null
        sum += amount
    }
    return sum
}

fun ObserveTransactionsUseCase.recordActivity(
    window: LongRange,
    currency: String,
    byTag: Boolean
): Flow<Map<Long, RecordActivity>> = invoke(
    TransactionFilterParams(fromTimestamp = window.first, toTimestamp = window.last + 1),
    PageRequest(limit = Int.MAX_VALUE, offset = 0)
).map { page ->
    val rows = mutableMapOf<Long, MutableList<Long>>()
    val incomes = mutableSetOf<Long>()
    for (item in page.items) {
        val tx = item.transaction
        if (tx.currencyCode != currency || (tx.type != TransactionType.EXPENSE && tx.type != TransactionType.INCOME)) continue
        if (byTag) {
            if (tx.type != TransactionType.EXPENSE) continue
            for (tag in item.tags) tag.id?.let { rows.getOrPut(it) { mutableListOf() }.add(tx.amount) }
        } else {
            if (tx.type == TransactionType.INCOME) incomes.add(tx.categoryId)
            rows.getOrPut(tx.categoryId) { mutableListOf() }.add(tx.amount)
        }
    }
    rows.mapValues { (id, amounts) -> RecordActivity(amounts.safeTotal(), id in incomes) }
}.flowOn(Dispatchers.Default)

fun DebtRepository.openBalances(currency: String): Flow<Map<Long, RecordActivity>> =
    observeAllDebts().map { rows ->
        rows.asSequence().map { it.debt }
            .filter { !it.isSettled && it.currencyCode == currency }
            .groupBy { it.personId }.mapValues { (_, debts) ->
                val credits = debts.filter { it.type == DebtType.OWED_TO_ME }.map { it.amount }.safeTotal()
                val debits = debts.filter { it.type == DebtType.OWED_BY_ME }.map { it.amount }.safeTotal()
                if (credits == null || debits == null) RecordActivity(null, false)
                else RecordActivity(kotlin.math.abs(credits - debits), credits > debits)
            }
    }.flowOn(Dispatchers.Default)
