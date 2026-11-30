package com.kazemieh.common

import com.kazemieh.common.model.Budget
import com.kazemieh.common.model.BudgetPeriod
import com.kazemieh.common.persiandatetime.domain.PersianDateTime
import com.kazemieh.common.persiandatetime.extensions.plus
import com.kazemieh.common.persiandatetime.extensions.toEpochMilliseconds
import com.kazemieh.common.persiandatetime.extensions.toPersianDateTime
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

@OptIn(ExperimentalTime::class)
fun budgetPeriodRange(
    startAt: Long,
    period: BudgetPeriod,
    timeZone: TimeZone = TimeZone.currentSystemDefault()
): Pair<Long, Long> {
    val startPdt = Instant.fromEpochMilliseconds(startAt).toPersianDateTime(timeZone)
    return when (period) {
        BudgetPeriod.DAILY -> {
            val from = startPdt.copy(hour = 0, minute = 0, second = 0).toEpochMilliseconds(timeZone)
            val to = startPdt.plus(1, DateTimeUnit.DAY).copy(hour = 0, minute = 0, second = 0).toEpochMilliseconds(timeZone)
            from to to
        }
        BudgetPeriod.WEEKLY -> {
            val dayStart = startPdt.copy(hour = 0, minute = 0, second = 0)
            val from = dayStart.toEpochMilliseconds(timeZone)
            val to = dayStart.plus(7, DateTimeUnit.DAY).toEpochMilliseconds(timeZone)
            from to to
        }
        BudgetPeriod.MONTHLY -> {
            val monthStart = PersianDateTime(startPdt.year, startPdt.month, 1, 0, 0, 0)
            val nextMonth = if (startPdt.month == 12) {
                PersianDateTime(startPdt.year + 1, 1, 1, 0, 0, 0)
            } else {
                PersianDateTime(startPdt.year, startPdt.month + 1, 1, 0, 0, 0)
            }
            monthStart.toEpochMilliseconds(timeZone) to nextMonth.toEpochMilliseconds(timeZone)
        }
        BudgetPeriod.YEARLY -> {
            val yearStart = PersianDateTime(startPdt.year, 1, 1, 0, 0, 0)
            val nextYear = PersianDateTime(startPdt.year + 1, 1, 1, 0, 0, 0)
            yearStart.toEpochMilliseconds(timeZone) to nextYear.toEpochMilliseconds(timeZone)
        }
    }
}

fun budgetMatchesTransaction(
    budget: Budget,
    categoryId: Long,
    transactionTimeMillis: Long,
    sourceId: Long?,
    tagIds: List<Long>,
    personIds: List<Long>,
    timeZone: TimeZone = TimeZone.currentSystemDefault()
): Boolean {
    if (budget.categoryId != categoryId) return false
    val (from, to) = budgetPeriodRange(budget.startAt, budget.period, timeZone)
    if (transactionTimeMillis !in from until to) return false
    if (budget.sourceId != null && budget.sourceId != sourceId) return false
    val bTags = budget.tagIds.orEmpty()
    if (bTags.isNotEmpty() && tagIds.none { it in bTags }) return false
    val bPersons = budget.personIds.orEmpty()
    if (bPersons.isNotEmpty() && personIds.none { it in bPersons }) return false
    return true
}
