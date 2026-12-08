package com.kazemieh.common.model

/** Financial impact shared by the domain command and persistence's authoritative old-row read. */
fun Transaction.balanceImpact(): Map<Long, Long> = when (type) {
    TransactionType.INCOME -> mapOf(sourceId to amount)
    TransactionType.EXPENSE -> mapOf(sourceId to -amount)
    TransactionType.TRANSFER -> buildMap {
        put(sourceId, -(amount + amountTransfer))
        sourceEndId?.let { put(it, amount) }
    }
    else -> emptyMap()
}
