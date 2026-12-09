package com.kazemieh.data.repository

import com.kazemieh.common.model.Debt
import com.kazemieh.common.model.DebtWithRelations
import com.kazemieh.data_contract.datasource.DebtLocalDataSource
import com.kazemieh.domain.repository.DebtRepository
import com.kazemieh.domain.repository.PreferenceRepository
import com.kazemieh.money.Currency
import com.kazemieh.preferences.FinTrackPreferences
import kotlinx.coroutines.flow.Flow

class DebtRepositoryImpl(
    private val localDataSource: DebtLocalDataSource,
    private val preferenceRepository: PreferenceRepository
) : DebtRepository {
    override fun observeAllDebts(): Flow<List<DebtWithRelations>> = localDataSource.observeAllDebts()

    override fun observeDebtsByPerson(personId: Long): Flow<List<DebtWithRelations>> =
        localDataSource.observeDebtsByPerson(personId)

    override suspend fun getDebtById(id: Long): Debt? = localDataSource.getDebtById(id)

    override suspend fun insertDebt(debt: Debt, tagIds: List<Long>): Long =
        localDataSource.insertDebt(debt.copy(currencyCode = selectedCurrencyCode()), tagIds)

    override suspend fun updateDebt(debt: Debt, tagIds: List<Long>): Int = localDataSource.updateDebt(debt, tagIds)

    override suspend fun deleteDebt(id: Long) = localDataSource.deleteDebt(id)

    override suspend fun settleDebt(id: Long) = localDataSource.settleDebt(id)

    private fun selectedCurrencyCode(): String =
        Currency.valueOf(preferenceRepository.getString(FinTrackPreferences.PREF_CURRENCY, "IRT")).code
}
