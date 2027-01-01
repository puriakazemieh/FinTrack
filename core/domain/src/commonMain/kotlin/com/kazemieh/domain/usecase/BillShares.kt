package com.kazemieh.domain.usecase

enum class ShareMode { EQUAL, PERCENT, AMOUNT }

data class BillShare(val whole: Long, val numerator: Long, val denominator: Long, val rounded: Long)

/** Exact rational parts, with largest-remainder allocation and stable member order for ties. */
fun previewBillShares(total: Long, mode: ShareMode, entries: List<String>): List<BillShare>? {
    if (total <= 0 || entries.size < 2) return null
    if (mode == ShareMode.AMOUNT) {
        var left = total
        return entries.map {
            val value = it.toLongOrNull() ?: return null
            if (value !in 0..left) return null
            left -= value
            BillShare(value, 0, 1, value)
        }.takeIf { left == 0L }
    }
    val denominator = if (mode == ShareMode.EQUAL) entries.size.toLong() else 100L
    var left = denominator
    val parts = entries.map {
        val weight = if (mode == ShareMode.EQUAL) 1L else it.toLongOrNull() ?: return null
        if (weight !in 0..left) return null
        left -= weight
        // Divide before multiplying, even when the amount is Long.MAX_VALUE.
        val tail = total % denominator * weight
        val whole = total / denominator * weight + tail / denominator
        BillShare(whole, tail % denominator, denominator, whole)
    }
    if (left != 0L) return null
    val extra = (total - parts.sumOf { it.whole }).toInt()
    val winners = parts.indices.sortedByDescending { parts[it].numerator }.take(extra).toSet()
    return parts.mapIndexed { index, part ->
        if (index in winners) part.copy(rounded = part.whole + 1) else part
    }
}

fun billShares(total: Long, mode: ShareMode, entries: List<String>, round: Boolean = false): List<Long>? =
    previewBillShares(total, mode, entries)?.takeIf { round || it.all { part -> part.numerator == 0L } }
        ?.map { it.rounded }
