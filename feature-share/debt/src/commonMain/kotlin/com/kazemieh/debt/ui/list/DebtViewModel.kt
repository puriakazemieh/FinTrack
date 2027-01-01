package com.kazemieh.debt.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.model.*
import com.kazemieh.designsystem.component.model.UiText
import com.kazemieh.domain.usecase.DebtUseCaseGroup
import fintrack.core.designsystem.generated.resources.debt_payment_changed
import fintrack.core.designsystem.generated.resources.debt_payment_invalid_amount
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.error_category_required_for_settlement
import fintrack.core.designsystem.generated.resources.error_settlement_currency_mismatch
import fintrack.core.designsystem.generated.resources.error_settlement_failed
import fintrack.core.designsystem.generated.resources.error_source_required_for_settlement
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class DebtViewModel(
    private val analytics: com.kazemieh.common.analytics.AnalyticsService,
    private val debtUseCases: DebtUseCaseGroup
) : ViewModel() {

    init {
        analytics.track(com.kazemieh.common.analytics.ProductEvent.DebtListViewed)
    }

    private val _state = MutableStateFlow(DebtState())
    val state: StateFlow<DebtState> = _state.asStateFlow()

    private val _effect = Channel<DebtEffect>(Channel.BUFFERED)
    val effect: Flow<DebtEffect> = _effect.receiveAsFlow()

    private val _searchQuery = MutableStateFlow("")
    private val _filterState = MutableStateFlow(FilterParams())

    private var observeJob: Job? = null

    fun onIntent(intent: DebtIntent) {
        when (intent) {
            is DebtIntent.ObserveAllDebts -> {
                analytics.track(com.kazemieh.common.analytics.ProductEvent.FeatureOpened("debt_list"))
                observeAllDebts()
            }
            is DebtIntent.SelectTab -> _state.update { it.copy(tab = intent.tab) }
            is DebtIntent.UpdateSearchQuery -> _searchQuery.value = intent.query
            is DebtIntent.ObserveDebtsByPerson -> observeDebtsByPerson(intent.personId)
            is DebtIntent.OpenSettlementSheet -> openSettlementSheet(intent.debt)
            DebtIntent.DismissSettlementSheet -> dismissSettlementSheet()
            is DebtIntent.UpdateSettlementPostAsTransaction -> updatePostAsTransaction(intent.enabled)
            is DebtIntent.SelectSettlementSource -> selectSettlementSource(intent.source)
            is DebtIntent.SelectSettlementCategory -> selectSettlementCategory(intent.category)
            is DebtIntent.SelectSettlementMode -> updateSettlementDraft { it.copy(partial = intent.partial) }
            is DebtIntent.SetSettlementAmount -> updateSettlementDraft {
                val amount = intent.amount
                if (amount.length <= 19 && amount.all(Char::isDigit)) {
                    it.copy(partialAmount = amount.map { digit -> digit.digitToInt().digitToChar() }.joinToString(""))
                } else it
            }
            is DebtIntent.ConfirmSettlement -> confirmSettlement(intent.description)
            is DebtIntent.DeleteDebt -> deleteDebt(intent.debtId)

            DebtIntent.OnFilterClick -> _state.update { it.copy(showFilterSheet = true) }
            DebtIntent.OnFilterSheetDismiss -> _state.update { it.copy(showFilterSheet = false) }
            DebtIntent.OnFilterReset -> {
                _filterState.update { FilterParams() }
                _state.update {
                    it.copy(
                        filterCategories = emptySet(),
                        filterSources = emptySet(),
                        filterTags = emptySet(),
                        filterPersons = emptySet()
                    )
                }
            }
            is DebtIntent.OnFilterUpdate -> {
                _filterState.update {
                    it.copy(
                        categories = intent.categories,
                        sources = intent.sources,
                        tags = intent.tags,
                        persons = intent.persons
                    )
                }
                _state.update {
                    it.copy(
                        filterCategories = intent.categories,
                        filterSources = intent.sources,
                        filterTags = intent.tags,
                        filterPersons = intent.persons
                    )
                }
            }
        }
    }

    private fun observeAllDebts() {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            debtUseCases.observeDebtsUseCase()
                .combine(_searchQuery) { debts, query -> debts to query }
                .combine(_filterState) { (debts, query), filters ->
                    val filtered = debts.filter { item ->
                        val inCategory = filters.categories.isEmpty() || filters.categories.any { it.id == item.debt.categoryId }
                        val inSource = filters.sources.isEmpty() || filters.sources.any { it.id == item.debt.sourceId }
                        val inTag = filters.tags.isEmpty() || item.tags.any { it.id in filters.tags.map { t -> t.id } }
                        val inPerson = filters.persons.isEmpty() || filters.persons.any { it.id == item.person.id }

                        val matchesQuery = item.person.name.contains(query, ignoreCase = true) ||
                            item.debt.description?.contains(query, ignoreCase = true) == true

                        inCategory && inSource && inTag && inPerson && matchesQuery
                    }
                    debts to filtered
                }
                .collect { (all, filtered) ->
                    val totalCredits = all.filter { it.debt.type == DebtType.OWED_TO_ME && !it.debt.isSettled }.sumOf { it.debt.amount }
                    val totalDebts = all.filter { it.debt.type == DebtType.OWED_BY_ME && !it.debt.isSettled }.sumOf { it.debt.amount }

                    _state.update {
                        it.copy(
                            debts = all,
                            filteredDebts = filtered,
                            searchQuery = _searchQuery.value,
                            totalCredits = totalCredits,
                            totalDebts = totalDebts
                        )
                    }
                }
        }
    }

    private fun observeDebtsByPerson(personId: Long) {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            debtUseCases.observeDebtsByPersonUseCase(personId).collect { debts ->
                _state.update { it.copy(debts = debts) }
            }
        }
    }

    private fun openSettlementSheet(debt: DebtWithRelations) {
        if (debt.debt.isSettled) return
        val expectedType = if (debt.debt.type == DebtType.OWED_TO_ME) {
            TransactionType.INCOME
        } else {
            TransactionType.EXPENSE
        }
        val initialSource = debt.source?.takeIf { it.currencyCode == debt.debt.currencyCode }
        val initialCategory = debt.category?.takeIf { it.type == expectedType }
        _state.update {
            it.copy(
                settlementSheet = DebtSettlementSheetState(
                    debt = debt,
                    postAsTransaction = false,
                    selectedSource = initialSource,
                    selectedCategory = initialCategory
                )
            )
        }
    }

    private fun dismissSettlementSheet() {
        val sheet = _state.value.settlementSheet ?: return
        if (sheet.isSubmitting) return
        _state.update { it.copy(settlementSheet = null) }
    }

    private fun updatePostAsTransaction(enabled: Boolean) {
        _state.update { current ->
            val sheet = current.settlementSheet ?: return@update current
            if (sheet.isSubmitting) return@update current
            current.copy(
                settlementSheet = sheet.copy(
                    postAsTransaction = enabled,
                    sourceError = null,
                    categoryError = null,
                    formError = null
                )
            )
        }
    }

    private fun selectSettlementSource(source: Source) {
        _state.update { current ->
            val sheet = current.settlementSheet ?: return@update current
            if (sheet.isSubmitting) return@update current
            val currencyMismatch = source.currencyCode != sheet.debt.debt.currencyCode
            current.copy(
                settlementSheet = sheet.copy(
                    selectedSource = source,
                    sourceError = if (currencyMismatch) {
                        UiText.StringResourceText(Res.string.error_settlement_currency_mismatch)
                    } else {
                        null
                    },
                    formError = null
                )
            )
        }
    }

    private fun selectSettlementCategory(category: Category) {
        _state.update { current ->
            val sheet = current.settlementSheet ?: return@update current
            if (sheet.isSubmitting) return@update current
            current.copy(
                settlementSheet = sheet.copy(
                    selectedCategory = category,
                    categoryError = null,
                    formError = null
                )
            )
        }
    }

    private fun updateSettlementDraft(edit: (DebtSettlementSheetState) -> DebtSettlementSheetState) {
        _state.update { current ->
            val sheet = current.settlementSheet ?: return@update current
            if (sheet.isSubmitting) current else current.copy(settlementSheet = edit(sheet).copy(formError = null))
        }
    }

    private fun confirmSettlement(description: String) {
        val sheet = _state.value.settlementSheet ?: return
        if (sheet.isSubmitting) return

        val amount = sheet.amountToSettle
        if (amount == null) {
            updateSettlementDraft { it.copy(formError = UiText.StringResourceText(Res.string.debt_payment_invalid_amount)) }
            return
        }
        val sourceId = sheet.selectedSource?.id
        val categoryId = sheet.selectedCategory?.id
        if (sheet.postAsTransaction) {
            val sourceError = when {
                sourceId == null -> UiText.StringResourceText(Res.string.error_source_required_for_settlement)
                sheet.selectedSource.currencyCode != sheet.debt.debt.currencyCode ->
                    UiText.StringResourceText(Res.string.error_settlement_currency_mismatch)
                else -> null
            }
            val categoryError = if (categoryId == null) {
                UiText.StringResourceText(Res.string.error_category_required_for_settlement)
            } else {
                null
            }
            if (sourceError != null || categoryError != null) {
                _state.update {
                    it.copy(
                        settlementSheet = sheet.copy(
                            sourceError = sourceError,
                            categoryError = categoryError,
                            formError = null
                        )
                    )
                }
                return
            }
        }

        _state.update {
            it.copy(
                settlementSheet = sheet.copy(
                    isSubmitting = true,
                    sourceError = null,
                    categoryError = null,
                    formError = null
                )
            )
        }

        viewModelScope.launch {
            val result = try {
                debtUseCases.settleDebtUseCase(
                    debtId = sheet.debt.debt.id,
                    description = description,
                    postAsTransaction = sheet.postAsTransaction,
                    sourceId = sourceId,
                    categoryId = categoryId,
                    settlementAmount = amount,
                    expectedDebt = sheet.debt.debt
                )
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }

            when (result) {
                is DebtSettlementResult.Settled -> {
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.DebtSettled)
                    _state.update { it.copy(settlementSheet = null) }
                    _effect.send(DebtEffect.SettlementSucceeded)
                }
                is DebtSettlementResult.PartiallySettled -> {
                    _state.update { it.copy(settlementSheet = null) }
                    _effect.send(DebtEffect.SettlementSucceeded)
                }
                DebtSettlementResult.DebtChanged -> {
                    _state.update { current ->
                        current.copy(settlementSheet = current.settlementSheet?.copy(
                            isSubmitting = false,
                            stale = true,
                            formError = UiText.StringResourceText(Res.string.debt_payment_changed)
                        ))
                    }
                }
                DebtSettlementResult.InvalidAmount -> {
                    _state.update { current ->
                        current.copy(settlementSheet = current.settlementSheet?.copy(
                            isSubmitting = false,
                            formError = UiText.StringResourceText(Res.string.debt_payment_invalid_amount)
                        ))
                    }
                }
                DebtSettlementResult.AlreadySettledOrNotFound -> {
                    _state.update { it.copy(settlementSheet = null) }
                }
                DebtSettlementResult.MissingSource -> {
                    _state.update { current ->
                        current.copy(
                            settlementSheet = current.settlementSheet?.copy(
                                isSubmitting = false,
                                sourceError = UiText.StringResourceText(Res.string.error_source_required_for_settlement)
                            )
                        )
                    }
                }
                DebtSettlementResult.MissingCategory -> {
                    _state.update { current ->
                        current.copy(
                            settlementSheet = current.settlementSheet?.copy(
                                isSubmitting = false,
                                categoryError = UiText.StringResourceText(Res.string.error_category_required_for_settlement)
                            )
                        )
                    }
                }
                DebtSettlementResult.CurrencyMismatch -> {
                    _state.update { current ->
                        current.copy(
                            settlementSheet = current.settlementSheet?.copy(
                                isSubmitting = false,
                                sourceError = UiText.StringResourceText(Res.string.error_settlement_currency_mismatch)
                            )
                        )
                    }
                }
                DebtSettlementResult.InvalidSourceOrCategory,
                DebtSettlementResult.BalanceOverflow,
                null -> {
                    _state.update { current ->
                        current.copy(
                            settlementSheet = current.settlementSheet?.copy(
                                isSubmitting = false,
                                formError = UiText.StringResourceText(Res.string.error_settlement_failed)
                            )
                        )
                    }
                }
            }
        }
    }

    private fun deleteDebt(debtId: Long) {
        viewModelScope.launch {
            debtUseCases.deleteDebtUseCase(debtId)
            analytics.track(com.kazemieh.common.analytics.ProductEvent.DebtDeleted)
        }
    }
}

data class DebtSettlementSheetState(
    val debt: DebtWithRelations,
    val postAsTransaction: Boolean = false,
    val selectedSource: Source? = null,
    val selectedCategory: Category? = null,
    val sourceError: UiText? = null,
    val categoryError: UiText? = null,
    val formError: UiText? = null,
    val isSubmitting: Boolean = false,
    val partial: Boolean = false,
    val partialAmount: String = "",
    val stale: Boolean = false
) {
    val amountToSettle: Long?
        get() = if (stale) null else if (!partial) debt.debt.amount.takeIf { it > 0 }
            else partialAmount.toLongOrNull()?.takeIf { it in 1 until debt.debt.amount }
}

enum class DebtTab {
    ALL, PAYABLE, RECEIVABLE, SETTLED;

    fun accepts(debt: Debt): Boolean = when (this) {
        ALL -> true
        PAYABLE -> !debt.isSettled && debt.type == DebtType.OWED_BY_ME
        RECEIVABLE -> !debt.isSettled && debt.type == DebtType.OWED_TO_ME
        SETTLED -> debt.isSettled
    }
}

data class DebtState(
    val debts: List<DebtWithRelations> = emptyList(),
    val tab: DebtTab = DebtTab.PAYABLE,
    val filteredDebts: List<DebtWithRelations> = emptyList(),
    val isLoading: Boolean = false,
    val searchQuery: String = "",
    val totalCredits: Long = 0,
    val totalDebts: Long = 0,
    val showFilterSheet: Boolean = false,
    val filterCategories: Set<Category> = emptySet(),
    val filterSources: Set<Source> = emptySet(),
    val filterTags: Set<Tag> = emptySet(),
    val filterPersons: Set<Person> = emptySet(),
    val settlementSheet: DebtSettlementSheetState? = null
)

sealed interface DebtIntent {
    data class SelectTab(val tab: DebtTab) : DebtIntent
    data object ObserveAllDebts : DebtIntent
    data class UpdateSearchQuery(val query: String) : DebtIntent
    data class ObserveDebtsByPerson(val personId: Long) : DebtIntent
    data class OpenSettlementSheet(val debt: DebtWithRelations) : DebtIntent
    data object DismissSettlementSheet : DebtIntent
    data class UpdateSettlementPostAsTransaction(val enabled: Boolean) : DebtIntent
    data class SelectSettlementSource(val source: Source) : DebtIntent
    data class SelectSettlementCategory(val category: Category) : DebtIntent
    data class SelectSettlementMode(val partial: Boolean) : DebtIntent
    data class SetSettlementAmount(val amount: String) : DebtIntent
    data class ConfirmSettlement(val description: String) : DebtIntent
    data class DeleteDebt(val debtId: Long) : DebtIntent

    data object OnFilterClick : DebtIntent
    data object OnFilterSheetDismiss : DebtIntent
    data object OnFilterReset : DebtIntent
    data class OnFilterUpdate(
        val categories: Set<Category>,
        val sources: Set<Source>,
        val tags: Set<Tag>,
        val persons: Set<Person>
    ) : DebtIntent
}

sealed interface DebtEffect {
    data object SettlementSucceeded : DebtEffect
}

private data class FilterParams(
    val categories: Set<Category> = emptySet(),
    val sources: Set<Source> = emptySet(),
    val tags: Set<Tag> = emptySet(),
    val persons: Set<Person> = emptySet()
)
