package com.kazemieh.domain.repository

import com.kazemieh.common.model.Budget
import com.kazemieh.common.model.BudgetPeriod
import com.kazemieh.common.model.BudgetWithProgress
import kotlinx.coroutines.flow.Flow

interface BudgetRepository {
    fun observeBudgetsWithProgress(from: Long, to: Long): Flow<List<BudgetWithProgress>>
    suspend fun getBudgetWithProgressByCategory(categoryId: Long): BudgetWithProgress?
    suspend fun getMatchingBudgetsWithProgress(
        categoryId: Long,
        transactionTimeMillis: Long,
        sourceId: Long? = null,
        tagIds: List<Long> = emptyList(),
        personIds: List<Long> = emptyList()
    ): List<BudgetWithProgress> = listOfNotNull(getBudgetWithProgressByCategory(categoryId))
    suspend fun getBudgetWithProgressById(id: Long): BudgetWithProgress? = null
    suspend fun getBudgetByCategoryId(categoryId: Long): Budget?
    suspend fun hasDuplicateBudget(
        categoryId: Long,
        period: BudgetPeriod,
        startAt: Long,
        excludeId: Long? = null
    ): Boolean = false
    suspend fun addBudget(budget: Budget): Long
    suspend fun updateBudget(budget: Budget): Int
    suspend fun deleteBudget(id: Long)
    suspend fun deleteBudgetsBySeriesId(seriesId: String) {}
    suspend fun getSpentAmountByCategory(categoryId: Long, from: Long, to: Long): Long
    suspend fun hasAnyBudgets(): Boolean
}
