package com.kazemieh.domain.usecase

import com.kazemieh.common.model.Budget
import com.kazemieh.common.model.BudgetPeriod
import com.kazemieh.common.model.BudgetWithProgress
import com.kazemieh.domain.repository.BudgetRepository
import kotlinx.coroutines.flow.Flow

class ObserveBudgetsWithProgressUseCase(private val repository: BudgetRepository) {
    operator fun invoke(from: Long, to: Long): Flow<List<BudgetWithProgress>> = repository.observeBudgetsWithProgress(from, to)
}

class AddBudgetUseCase(private val repository: BudgetRepository) {
    suspend operator fun invoke(budget: Budget) = repository.addBudget(budget)
}

class UpdateBudgetUseCase(private val repository: BudgetRepository) {
    suspend operator fun invoke(budget: Budget) = repository.updateBudget(budget)
}

class DeleteBudgetUseCase(private val repository: BudgetRepository) {
    suspend operator fun invoke(id: Long) = repository.deleteBudget(id)
    suspend fun deleteSeries(seriesId: String) = repository.deleteBudgetsBySeriesId(seriesId)
}

class GetBudgetByCategoryIdUseCase(private val repository: BudgetRepository) {
    suspend operator fun invoke(categoryId: Long) = repository.getBudgetByCategoryId(categoryId)
}

class HasDuplicateBudgetUseCase(private val repository: BudgetRepository) {
    suspend operator fun invoke(
        categoryId: Long,
        period: BudgetPeriod,
        startAt: Long,
        excludeId: Long? = null
    ): Boolean = repository.hasDuplicateBudget(categoryId, period, startAt, excludeId)
}

class GetBudgetSpentAmountUseCase(private val repository: BudgetRepository) {
    suspend operator fun invoke(categoryId: Long, from: Long, to: Long) =
        repository.getSpentAmountByCategory(categoryId, from, to)
}

class HasAnyBudgetsUseCase(private val repository: BudgetRepository) {
    suspend operator fun invoke() = repository.hasAnyBudgets()
}

class GetBudgetWithProgressByIdUseCase(private val repository: BudgetRepository) {
    suspend operator fun invoke(id: Long) = repository.getBudgetWithProgressById(id)
}
