package com.kazemieh.domain.usecase

import com.kazemieh.common.budgetPeriodRange
import com.kazemieh.common.model.BudgetWithProgress
import com.kazemieh.common.model.PageRequest
import com.kazemieh.common.model.TransactionFilterParams
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.model.TransactionWithRelations
import com.kazemieh.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

fun interface ObserveBudgetExpenses {
    operator fun invoke(item: BudgetWithProgress): Flow<List<TransactionWithRelations>>
}

/** Same exclusive end, category, source and membership predicates as the budget total. */
class ObserveBudgetExpensesUseCase(private val repository: TransactionRepository) : ObserveBudgetExpenses {
    override fun invoke(item: BudgetWithProgress) = flow {
        val budget = item.budget
        val (from, until) = budgetPeriodRange(budget.startAt, budget.period)
        val filters = TransactionFilterParams(
            type = TransactionType.EXPENSE.count,
            categories = setOfNotNull(item.category),
            isAllCategories = false,
            sources = setOfNotNull(budget.sourceId?.let { repository.getSourceById(it) }),
            isAllSources = budget.sourceId == null,
            tags = budget.tagIds.orEmpty().mapNotNull { repository.getTagById(it) }.toSet(),
            isAllTags = budget.tagIds.isNullOrEmpty(),
            persons = budget.personIds.orEmpty().mapNotNull { repository.getPersonById(it) }.toSet(),
            isAllPersons = budget.personIds.isNullOrEmpty(),
            fromTimestamp = from,
            toTimestamp = until
        )
        emitAll(repository.observeTransactions(filters, PageRequest(limit = 2, offset = 0)).map { it.items })
    }
}
