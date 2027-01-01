package com.kazemieh.check.ui.list

import androidx.lifecycle.ViewModel
import com.kazemieh.domain.usecase.GetSourceByIdUseCase
import com.kazemieh.domain.usecase.GetCategoryUseCase
import com.kazemieh.domain.usecase.GetTagByIdUseCase
import kotlinx.coroutines.Job
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.model.Category
import com.kazemieh.common.model.Check
import com.kazemieh.common.model.CheckStatus
import com.kazemieh.common.model.Person
import com.kazemieh.common.model.Source
import com.kazemieh.common.model.Tag
import com.kazemieh.common.model.Transaction
import com.kazemieh.common.model.TransactionType
import com.kazemieh.domain.usecase.AddTransactionUseCase
import com.kazemieh.domain.usecase.CheckUseCaseGroup
import com.kazemieh.domain.usecase.GetDefaultCategoryUseCase
import com.kazemieh.domain.usecase.GetDefaultFinancialSourceUseCase
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.check_passed_transaction_description
import kotlin.time.Clock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

class CheckListViewModel(
    private val analytics: com.kazemieh.common.analytics.AnalyticsService,
    private val checkUseCases: CheckUseCaseGroup,
    private val addTransactionUseCase: AddTransactionUseCase,
    private val getDefaultCategoryUseCase: GetDefaultCategoryUseCase,
    private val getDefaultFinancialSourceUseCase: GetDefaultFinancialSourceUseCase,
    private val getSourceByIdUseCase: GetSourceByIdUseCase,
    private val getCategoryUseCase: GetCategoryUseCase,
    private val getTagByIdUseCase: GetTagByIdUseCase
) : ViewModel() {
    private val _state = MutableStateFlow(CheckListState())
    val state: StateFlow<CheckListState> = _state.asStateFlow()

    private var detailsJob: Job? = null
    private val searchQuery = MutableStateFlow("")
    private val filterCategories = MutableStateFlow<Set<Category>>(emptySet())
    private val filterSources = MutableStateFlow<Set<Source>>(emptySet())
    private val filterTags = MutableStateFlow<Set<Tag>>(emptySet())
    private val filterPersons = MutableStateFlow<Set<Person>>(emptySet())

    init {
        analytics.track(com.kazemieh.common.analytics.ProductEvent.CheckListViewed)
        analytics.track(com.kazemieh.common.analytics.ProductEvent.FeatureOpened("check_list"))
        observeChecks()
    }

    fun onIntent(intent: CheckListIntent) {
        when (intent) {
            is CheckListIntent.UpdateSearchQuery -> searchQuery.value = intent.query
            is CheckListIntent.LoadDetails -> loadDetails(intent.checkId)
            CheckListIntent.OpenFilters -> _state.update { it.copy(showFilterSheet = true) }
            CheckListIntent.DismissFilters -> _state.update { it.copy(showFilterSheet = false) }
            CheckListIntent.ResetFilters -> {
                filterCategories.value = emptySet()
                filterSources.value = emptySet()
                filterTags.value = emptySet()
                filterPersons.value = emptySet()
            }
            is CheckListIntent.UpdateFilters -> {
                filterCategories.value = intent.categories
                filterSources.value = intent.sources
                filterTags.value = intent.tags
                filterPersons.value = intent.persons
            }
            is CheckListIntent.UpdateStatus -> {
                val check = _state.value.checks.find { it.id == intent.checkId }
                if (check?.status == CheckStatus.PENDING && intent.newStatus == CheckStatus.PASSED) {
                    if (intent.recordTransaction == null) {
                        _state.update {
                            it.copy(confirmTransactionForCheckId = intent.checkId, confirmTransactionForNewStatus = intent.newStatus)
                        }
                    } else {
                        updateStatus(intent.checkId, intent.newStatus, intent.recordTransaction)
                    }
                } else {
                    updateStatus(intent.checkId, intent.newStatus, false)
                }
            }
            is CheckListIntent.SubmitStatusUpdate -> {
                _state.update { it.copy(confirmTransactionForCheckId = null, confirmTransactionForNewStatus = null) }
                updateStatus(intent.checkId, intent.newStatus, intent.createTransaction)
            }
            CheckListIntent.CancelStatusUpdate -> {
                _state.update { it.copy(confirmTransactionForCheckId = null, confirmTransactionForNewStatus = null) }
            }
            is CheckListIntent.DeleteCheck -> deleteCheck(intent.checkId)
        }
    }

    private fun loadDetails(checkId: Long?) {
        detailsJob?.cancel()
        _state.update { it.copy(detailsForId = null, detailSource = null, detailCategory = null, detailTags = emptyList()) }
        val check = _state.value.checks.firstOrNull { it.id == checkId } ?: return
        detailsJob = viewModelScope.launch {
            val source = check.sourceId?.let { getSourceByIdUseCase(it) }
            val category = check.categoryId?.let { getCategoryUseCase(it) }
            val tags = check.tagIds.orEmpty().mapNotNull { getTagByIdUseCase(it) }
            _state.update { it.copy(detailsForId = check.id, detailSource = source, detailCategory = category, detailTags = tags) }
        }
    }

    private fun observeChecks() {
        viewModelScope.launch {
            combine(
                checkUseCases.observeAllChecksUseCase(),
                searchQuery,
                filterCategories,
                filterSources,
                filterTags,
                filterPersons
            ) { values ->
                val checks = values[0] as List<Check>
                val query = values[1] as String
                val categories = values[2] as Set<Category>
                val sources = values[3] as Set<Source>
                val tags = values[4] as Set<Tag>
                val persons = values[5] as Set<Person>
                val filtered = checks.filter { check ->
                    val matchesSearch = query.isBlank() ||
                        check.personName?.contains(query, ignoreCase = true) == true ||
                        check.description?.contains(query, ignoreCase = true) == true ||
                        check.serialNumber?.contains(query.map { digit -> digit.digitToIntOrNull()?.digitToChar() ?: digit }
                            .joinToString(""), ignoreCase = true) == true
                    val matchesCategory = categories.isEmpty() || check.categoryId in categories.mapNotNull { it.id }.toSet()
                    val matchesSource = sources.isEmpty() || check.sourceId in sources.mapNotNull { it.id }.toSet()
                    val matchesTags = tags.isEmpty() || check.tagIds.orEmpty().any { it in tags.mapNotNull { tag -> tag.id }.toSet() }
                    val matchesPerson = persons.isEmpty() || check.personId in persons.mapNotNull { it.id }.toSet()
                    matchesSearch && matchesCategory && matchesSource && matchesTags && matchesPerson
                }
                CheckResult(checks, filtered, categories, sources, tags, persons)
            }.collect { result ->
                _state.update {
                    it.copy(
                        checks = result.all,
                        filteredChecks = result.filtered,
                        searchQuery = searchQuery.value,
                        filterCategories = result.categories,
                        filterSources = result.sources,
                        filterTags = result.tags,
                        filterPersons = result.persons
                    )
                }
            }
        }
    }

    private fun updateStatus(checkId: Long, newStatus: CheckStatus, createTransaction: Boolean) {
        viewModelScope.launch {
            _state.value.checks.find { it.id == checkId }?.let { check ->
                checkUseCases.updateCheckUseCase(check.copy(status = newStatus))
                analytics.track(com.kazemieh.common.analytics.ProductEvent.CheckStatusChanged)
                if (createTransaction && newStatus == CheckStatus.PASSED) {
                    val defaultCat = if (check.categoryId == null) getDefaultCategoryUseCase(if (check.isIncoming) TransactionType.INCOME else TransactionType.EXPENSE).id else null
                    val defaultSrc = if (check.sourceId == null) getDefaultFinancialSourceUseCase()?.id else null
                    
                    val transaction = Transaction(
                        id = 0L,
                        amount = check.amount,
                        timeStamp = Clock.System.now().toEpochMilliseconds(),
                        categoryId = check.categoryId ?: defaultCat ?: 0L,
                        sourceId = check.sourceId ?: defaultSrc ?: 0L,
                        type = if (check.isIncoming) TransactionType.INCOME else TransactionType.EXPENSE,
                        description = getString(
                            Res.string.check_passed_transaction_description,
                            check.description.orEmpty()
                        )
                    )
                    addTransactionUseCase(
                        transaction = transaction,
                        tagIds = check.tagIds ?: emptyList(),
                        personIds = listOf(check.personId)
                    )
                }
            }
        }
    }

    private fun deleteCheck(checkId: Long) {
        viewModelScope.launch { 
            checkUseCases.deleteCheckUseCase(checkId) 
            analytics.track(com.kazemieh.common.analytics.ProductEvent.CheckDeleted)
        }
    }

    private data class CheckResult(
        val all: List<Check>,
        val filtered: List<Check>,
        val categories: Set<Category>,
        val sources: Set<Source>,
        val tags: Set<Tag>,
        val persons: Set<Person>
    )
}

data class CheckListState(
    val checks: List<Check> = emptyList(),
    val filteredChecks: List<Check> = emptyList(),
    val isLoading: Boolean = false,
    val searchQuery: String = "",
    val detailsForId: Long? = null,
    val detailSource: Source? = null,
    val detailCategory: Category? = null,
    val detailTags: List<Tag> = emptyList(),
    val showFilterSheet: Boolean = false,
    val filterCategories: Set<Category> = emptySet(),
    val filterSources: Set<Source> = emptySet(),
    val filterTags: Set<Tag> = emptySet(),
    val filterPersons: Set<Person> = emptySet(),
    val confirmTransactionForCheckId: Long? = null,
    val confirmTransactionForNewStatus: CheckStatus? = null
)

sealed interface CheckListIntent {
    data class LoadDetails(val checkId: Long?) : CheckListIntent
    data class UpdateSearchQuery(val query: String) : CheckListIntent
    data object OpenFilters : CheckListIntent
    data object DismissFilters : CheckListIntent
    data object ResetFilters : CheckListIntent
    data class UpdateFilters(
        val categories: Set<Category>,
        val sources: Set<Source>,
        val tags: Set<Tag>,
        val persons: Set<Person>
    ) : CheckListIntent
    data class UpdateStatus(
        val checkId: Long,
        val newStatus: CheckStatus,
        val recordTransaction: Boolean? = null
    ) : CheckListIntent
    data class SubmitStatusUpdate(val checkId: Long, val newStatus: CheckStatus, val createTransaction: Boolean) : CheckListIntent
    data object CancelStatusUpdate : CheckListIntent
    data class DeleteCheck(val checkId: Long) : CheckListIntent
}
