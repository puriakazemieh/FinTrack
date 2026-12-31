package com.kazemieh.domain.usecase

data class BalanceStep(val event: ScheduledAmount, val balance: Long)

data class BalanceProjection(val opening: Long, val steps: List<BalanceStep>) {
    val closing get() = steps.lastOrNull()?.balance ?: opening
    val minimum get() = minOf(opening, steps.minOfOrNull { it.balance } ?: opening)
    fun shortfall(limit: Long): Long {
        require(limit >= 0)
        if (minimum >= limit) return 0
        require(minimum >= limit - Long.MAX_VALUE)
        return limit - minimum
    }
}

private fun Long.checkedAdd(delta: Long): Long {
    val result = this + delta
    require((this xor result) and (delta xor result) >= 0)
    return result
}

/** A scenario is a pure calculation. Excluded cheques retain their date on the chart. */
fun BalanceSchedule.project(
    currency: String, account: Long?, includeReceipts: Boolean, delayed: Set<Long>
): BalanceProjection {
    val selected = sources.filter { it.currencyCode == currency && (account == null || it.id == account) }
    require(selected.isNotEmpty())
    val opening = selected.fold(0L) { sum, source -> sum.checkedAdd(source.balance) }
    var balance = opening
    val steps = entries.filter { it.currency == currency && (account == null || it.account == account) }
        .sortedBy { it.timestamp }.map { item ->
            val skip = item.change > 0 && (!includeReceipts || item.incomingCheckId in delayed)
            if (!skip) balance = balance.checkedAdd(item.change)
            BalanceStep(item.copy(change = if (skip) 0 else item.change), balance)
        }
    return BalanceProjection(opening, steps)
}
