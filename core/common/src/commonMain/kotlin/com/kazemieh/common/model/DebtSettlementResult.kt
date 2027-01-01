package com.kazemieh.common.model

sealed interface DebtSettlementResult {
    data class Settled(val transactionId: Long? = null) : DebtSettlementResult
    data class PartiallySettled(val remaining: Long, val transactionId: Long? = null) : DebtSettlementResult
    data object DebtChanged : DebtSettlementResult
    data object InvalidAmount : DebtSettlementResult
    data object AlreadySettledOrNotFound : DebtSettlementResult
    data object MissingSource : DebtSettlementResult
    data object MissingCategory : DebtSettlementResult
    data object InvalidSourceOrCategory : DebtSettlementResult
    data object CurrencyMismatch : DebtSettlementResult
    data object BalanceOverflow : DebtSettlementResult
}
