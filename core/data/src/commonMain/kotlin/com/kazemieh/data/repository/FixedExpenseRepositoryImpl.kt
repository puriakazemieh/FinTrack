package com.kazemieh.data.repository

import com.kazemieh.common.model.FixedExpense
import com.kazemieh.common.model.FixedExpensePosting
import com.kazemieh.data_contract.datasource.FixedExpenseLocalDataSource
import com.kazemieh.domain.repository.FixedExpenseRepository
import com.kazemieh.domain.repository.PreferenceRepository
import com.kazemieh.money.Currency
import com.kazemieh.preferences.FinTrackPreferences
import kotlinx.coroutines.flow.Flow

class FixedExpenseRepositoryImpl(
    private val localDataSource: FixedExpenseLocalDataSource,
    private val preferenceRepository: PreferenceRepository
) : FixedExpenseRepository {
    override fun observeFixedExpensePostings(): Flow<List<FixedExpensePosting>> =
        localDataSource.observeFixedExpensePostings()
    override suspend fun getFixedExpensePostings(expenseId: Long): List<FixedExpensePosting> =
        localDataSource.getFixedExpensePostings(expenseId)
    override suspend fun insertFixedExpense(expense: FixedExpense): Long =
        localDataSource.insertFixedExpense(expense.copy(currencyCode = selectedCurrencyCode()))
    override suspend fun updateFixedExpense(expense: FixedExpense) = localDataSource.updateFixedExpense(expense)
    override suspend fun deleteFixedExpense(id: Long) = localDataSource.deleteFixedExpense(id)
    override suspend fun getFixedExpenseById(id: Long): FixedExpense? = localDataSource.getFixedExpenseById(id)
    override fun observeAllFixedExpenses(): Flow<List<FixedExpense>> = localDataSource.observeAllFixedExpenses()
    override fun observeFixedExpensesFiltered(
        query: String?,
        categoryIds: List<Long>,
        sourceIds: List<Long>,
        tagIds: List<Long>,
        personIds: List<Long>
    ): Flow<List<FixedExpense>> = localDataSource.observeFixedExpensesFiltered(
        query, categoryIds, sourceIds, tagIds, personIds
    )

    override suspend fun updateNextDueDate(id: Long, nextDueDate: Long) = localDataSource.updateNextDueDate(id, nextDueDate)

    private fun selectedCurrencyCode(): String =
        Currency.valueOf(preferenceRepository.getString(FinTrackPreferences.PREF_CURRENCY, "IRT")).code
}
