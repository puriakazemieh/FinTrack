package com.kazemieh.domain.usecase

enum class ShareMode { EQUAL, PERCENT, AMOUNT }

/** Whole currency units only. Never silently discard fractions or exceed the bill. */
fun billShares(total: Long, mode: ShareMode, entries: List<String>): List<Long>? {
    if (total <= 0 || entries.size < 2) return null
    if (mode == ShareMode.EQUAL) {
        if (total % entries.size != 0L) return null
        return List(entries.size) { total / entries.size }
    }
    var remaining = if (mode == ShareMode.PERCENT) 100L else total
    val shares = entries.map { field ->
        val value = field.toLongOrNull() ?: return null
        if (value !in 0..remaining) return null
        remaining -= value
        if (mode == ShareMode.AMOUNT) value else {
            val fraction = total % 100 * value
            if (fraction % 100 != 0L) return null
            total / 100 * value + fraction / 100
        }
    }
    return shares.takeIf { remaining == 0L }
}
