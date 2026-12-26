package com.kazemieh.common.model

import kotlin.random.Random
import kotlin.time.Clock
import kotlinx.serialization.Serializable

@Serializable
data class Budget(
    val id: Long? = null,
    val categoryId: Long,
    val amount: Long,
    val period: BudgetPeriod,
    val startAt: Long,
    val tagIds: List<Long>? = null,
    val sourceId: Long? = null,
    val personIds: List<Long>? = null,
    val isAlertEnabled: Boolean = true,
    val currencyCode: String = "IRT",
    val seriesId: String = "",
    override val updatedAt: Long = 0,
    override val syncStatus: SyncStatus = SyncStatus.SYNCED
) : SyncableEntity {
    fun canonicalSeriesSignature(): String {
        val sortedTags = tagIds.orEmpty().distinct().sorted().joinToString(",")
        val sortedPersons = personIds.orEmpty().distinct().sorted().joinToString(",")
        return "$categoryId|${period.name}|${sourceId?.toString() ?: ""}|$sortedTags|$sortedPersons"
    }

    fun resolvedSeriesId(): String = seriesId.trim().takeIf { it.isNotEmpty() } ?: canonicalSeriesSignature()

    companion object {
        fun generateSeriesId(nowMillis: Long = Clock.System.now().toEpochMilliseconds()): String {
            val suffix = Random.nextInt(100_000, 999_999)
            return "ser_${nowMillis}_$suffix"
        }
    }
}

@Serializable
enum class BudgetPeriod {
    DAILY, WEEKLY, MONTHLY, YEARLY
}

class DuplicateBudgetException(
    message: String = "Duplicate budget for category and period"
) : IllegalStateException(message)

data class BudgetWithProgress(
    val budget: Budget,
    val category: Category?,
    val spentAmount: Long,
    val progress: Float // 0.0 to 1.0+
) {
    fun exactPercentage(): Int {
        val amount = budget.amount
        if (amount <= 0L || spentAmount <= 0L) return 0
        val whole = spentAmount / amount
        if (whole > Int.MAX_VALUE / 100L) return Int.MAX_VALUE
        val remainder = spentAmount % amount
        var accumulated = 0L
        var fraction = 0L
        // Long division of remainder * 100, without overflowing or rounding through Double.
        repeat(100) {
            if (accumulated >= amount - remainder) {
                accumulated -= amount - remainder
                fraction++
            } else {
                accumulated += remainder
            }
        }
        return (whole * 100L + fraction).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }
}
