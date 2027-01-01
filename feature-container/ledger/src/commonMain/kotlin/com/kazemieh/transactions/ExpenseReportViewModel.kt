package com.kazemieh.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.model.ExpenseCategoryTotal
import com.kazemieh.common.model.TransactionFilterParams
import com.kazemieh.common.model.TransactionType
import com.kazemieh.domain.repository.TransactionRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

data class ExpenseReportState(
    val totals: List<ExpenseCategoryTotal> = emptyList(),
    val loading: Boolean = true,
    val failed: Boolean = false,
    val query: TransactionFilterParams? = null
)

sealed interface ExpenseReportIntent {
    data class ShowPeriod(val from: Long, val until: Long) : ExpenseReportIntent
}

class ExpenseReportViewModel(private val repository: TransactionRepository) : ViewModel() {
    private val _state = MutableStateFlow(ExpenseReportState())
    val state = _state.asStateFlow()
    private var reportJob: Job? = null

    fun onIntent(intent: ExpenseReportIntent) {
        when (intent) {
            is ExpenseReportIntent.ShowPeriod -> {
                reportJob?.cancel()
                _state.value = ExpenseReportState()
                val query = TransactionFilterParams(
                    type = TransactionType.EXPENSE.count,
                    fromTimestamp = intent.from,
                    toTimestamp = intent.until
                )
                reportJob = viewModelScope.launch {
                    repository.observeExpenseCategoryTotals(intent.from, intent.until)
                        .catch { _state.value = ExpenseReportState(loading = false, failed = true) }
                        .collect { totals -> _state.value = ExpenseReportState(totals, loading = false, query = query) }
                }
            }
        }
    }
}
