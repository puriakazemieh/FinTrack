package com.kazemieh.goals.presentation

/** Shared by the preview and the final update, which can read a newer saved balance. */
internal fun balanceAfterContribution(saved: Long, amount: Long?): Long? {
    if (amount == null || amount <= 0L || saved > Long.MAX_VALUE - amount) return null
    return saved + amount
}
