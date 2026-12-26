package com.kazemieh.data.repository

import com.kazemieh.common.model.Budget
import com.kazemieh.common.model.BudgetPeriod
import com.kazemieh.common.model.BudgetWithProgress
import com.kazemieh.data_contract.datasource.BudgetLocalDataSource
import com.kazemieh.domain.repository.BudgetRepository
import com.kazemieh.money.Currency
import com.kazemieh.preferences.FinTrackPreferences
import kotlinx.coroutines.flow.Flow

class BudgetRepositoryImpl(
    private val localDataSource: BudgetLocalDataSource
,
    private val preferenceRepository: com.kazemieh.domain.repository.PreferenceRepository
) : BudgetRepository {
    override fun observeBudgetsWithProgress(from: Long, to: Long): Flow<List<BudgetWithProgress>> {
        return localDataSource.observeBudgetsWithProgress(from, to)
    }

    override suspend fun getBudgetWithProgressByCategory(categoryId: Long): BudgetWithProgress? {
        return localDataSource.getBudgetWithProgressByCategory(categoryId)
    }

    override suspend fun getMatchingBudgetsWithProgress(
        categoryId: Long,
        transactionTimeMillis: Long,
        sourceId: Long?,
        tagIds: List<Long>,
        personIds: List<Long>
    ): List<BudgetWithProgress> {
        return localDataSource.getMatchingBudgetsWithProgress(
            categoryId = categoryId,
            transactionTimeMillis = transactionTimeMillis,
            sourceId = sourceId,
            tagIds = tagIds,
            personIds = personIds
        )
    }

    override suspend fun getBudgetWithProgressById(id: Long): BudgetWithProgress? {
        return localDataSource.getBudgetWithProgressById(id)
    }

    override suspend fun getBudgetByCategoryId(categoryId: Long): Budget? {
        return localDataSource.getBudgetByCategoryId(categoryId)
    }

    override suspend fun hasDuplicateBudget(
        categoryId: Long,
        period: BudgetPeriod,
        startAt: Long,
        excludeId: Long?
    ): Boolean {
        return localDataSource.hasDuplicateBudget(categoryId, period, startAt, excludeId)
    }

    override suspend fun addBudget(budget: Budget): Long {
        val code = selectedCurrencyCode()
        return localDataSource.addBudget(budget.copy(currencyCode = code))
    }

    override suspend fun updateBudget(budget: Budget): Int {
        return localDataSource.updateBudget(budget)
    }

    override suspend fun deleteBudget(id: Long) {
        localDataSource.deleteBudget(id)
    }

    override suspend fun deleteBudgetsBySeriesId(seriesId: String) {
        localDataSource.deleteBudgetsBySeriesId(seriesId)
    }

    override suspend fun getSpentAmountByCategory(categoryId: Long, from: Long, to: Long): Long {
        return localDataSource.getSpentAmountByCategory(categoryId, from, to)
    }

    override suspend fun hasAnyBudgets(): Boolean {
        return localDataSource.hasAnyBudgets()
    }

    private fun selectedCurrencyCode(): String =
        Currency.valueOf(preferenceRepository.getString(FinTrackPreferences.PREF_CURRENCY, "IRT")).code
}
