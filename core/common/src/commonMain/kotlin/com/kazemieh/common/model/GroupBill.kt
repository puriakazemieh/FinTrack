package com.kazemieh.common.model

import kotlinx.serialization.Serializable

@Serializable
data class GroupBill(
    val id: Long, val name: String, val title: String, val currency: String,
    val account: String, val transactionId: Long?, val timestamp: Long,
    val payer: Int, val members: List<String>, val shares: List<Long>,
    val received: Map<Int, Long> = emptyMap(),
    val sourceId: Long? = null, val updatedAt: Long = timestamp
) {
    val total get() = shares.sum()
    val outstanding get() = members.indices.filter { it != payer && shares[it] > 0 && it !in received }
    val remaining get() = outstanding.sumOf { shares[it] }
    val personalBalance get() = if (payer == 0) remaining else if (0 in outstanding) -shares[0] else 0
}
