package com.kazemieh.domain.util

import com.kazemieh.common.model.Budget
import com.kazemieh.common.model.BudgetPeriod
import kotlinx.datetime.TimeZone

fun budgetPeriodRange(
    startAt: Long,
    period: BudgetPeriod,
    timeZone: TimeZone = TimeZone.currentSystemDefault()
): Pair<Long, Long> = com.kazemieh.common.budgetPeriodRange(startAt, period, timeZone)

fun budgetMatchesTransaction(
    budget: Budget,
    categoryId: Long,
    transactionTimeMillis: Long,
    sourceId: Long?,
    tagIds: List<Long>,
    personIds: List<Long>,
    timeZone: TimeZone = TimeZone.currentSystemDefault()
): Boolean = com.kazemieh.common.budgetMatchesTransaction(
    budget = budget,
    categoryId = categoryId,
    transactionTimeMillis = transactionTimeMillis,
    sourceId = sourceId,
    tagIds = tagIds,
    personIds = personIds,
    timeZone = timeZone
)
