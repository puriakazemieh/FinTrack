package com.kazemieh.person.ui.list

import com.kazemieh.domain.usecase.RecordActivity
import com.kazemieh.domain.usecase.openBalances
import kotlinx.coroutines.flow.catch
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.model.Person
import com.kazemieh.designsystem.component.model.ItemUi
import com.kazemieh.designsystem.component.model.toItemUi
import com.kazemieh.domain.usecase.ObservePersonsUseCase
import com.kazemieh.domain.usecase.UpdatePersonPositionsUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PersonViewModel(
    private val analytics: com.kazemieh.common.analytics.AnalyticsService,
    private val observePersonsUseCase: ObservePersonsUseCase,
    private val updatePersonPositionsUseCase: UpdatePersonPositionsUseCase,
    private val checks: com.kazemieh.domain.repository.CheckRepository,
    private val debts: com.kazemieh.domain.repository.DebtRepository
) : ViewModel() {

    init {
        analytics.track(com.kazemieh.common.analytics.ProductEvent.PersonListViewed)
    }

    private val _state = MutableStateFlow(PersonState())
    val state = _state.asStateFlow()

    private val _effect = Channel<PersonEffect>()
    val effect = _effect.receiveAsFlow()

    private val _searchQuery = MutableStateFlow("")

    private var activityJob: kotlinx.coroutines.Job? = null

    fun onIntent(intent: PersonIntent) {
        when (intent) {
            is PersonIntent.ObserveActivity -> {
                activityJob?.cancel()
                activityJob = viewModelScope.launch {
                    debts.openBalances(intent.currency)
                        .catch { emit(emptyMap()) }
                        .combine(checks.observeAllChecks().catch { emit(emptyList()) }) { totals, records ->
                            val next = records.asSequence()
                                .filter { it.status == com.kazemieh.common.model.CheckStatus.PENDING && it.currencyCode == intent.currency }
                                .sortedByDescending { it.dueDate }
                                .associateBy { it.personId }
                            totals to next
                        }
                        .collect { (totals, next) ->
                            _state.update { it.copy(activity = totals, nextChecks = next) }
                        }
                }
            }
            PersonIntent.GetAllPerson -> {
                analytics.track(com.kazemieh.common.analytics.ProductEvent.FeatureOpened("person_list"))
                loadAllPersons()
            }

            is PersonIntent.UpdateSearchQuery -> _searchQuery.value = intent.query

            is PersonIntent.SetSelectedPerson -> {
                val current = _state.value.initialSelectionIds
                val person = intent.person
                val selectedPersons =
                    if (current.contains(person))
                        current - person
                    else
                        current + person

                _state.update {
                    it.copy(initialSelectionIds = selectedPersons, showAddPerson = false)
                }
            }

            is PersonIntent.SetAllSelectedPersons -> _state.update {
                it.copy(
                    initialSelectionIds = intent.persons?.toSet() ?: emptySet()
                )
            }


            is PersonIntent.ShowAddPerson -> _state.update {
                it.copy(showAddPerson = !state.value.showAddPerson, selectedPerson = null)
            }

            is PersonIntent.OnDeleteClick -> _state.update {
                it.copy(
                    isDeleteShow = !_state.value.isDeleteShow,
                    selectedPerson = intent.person
                )
            }

            is PersonIntent.OnEditClick -> _state.update {
                it.copy(
                    showAddPerson = true,
                    selectedPerson = intent.person
                )
            }

            PersonIntent.OnDismiss -> {
                viewModelScope.launch {
                    _effect.send(PersonEffect.OnDismiss)
                }
            }

            PersonIntent.ResetFlags -> {
                _state.update {
                    it.copy(
                        showAddPerson = false,
                        isDeleteShow = false,
                        selectedPerson = null,
                        isReorderShow = false
                    )
                }
            }

            PersonIntent.OnToggleReorder -> {
                _state.update { it.copy(isReorderShow = !it.isReorderShow) }
            }

            is PersonIntent.UpdatePositions -> {
                analytics.track(com.kazemieh.common.analytics.ProductEvent.PersonReordered)
                viewModelScope.launch {
                    updatePersonPositionsUseCase(intent.positions)
                }
            }

            is PersonIntent.SelectedPerson -> {
                viewModelScope.launch {
                    if (intent.person != null) {
                        _effect.send(PersonEffect.OnPersonSelected(intent.person))
                        _searchQuery.value = ""
                        _state.update { PersonState() }
                    }
                }
            }

        }
    }

    private var personsJob: kotlinx.coroutines.Job? = null

    private fun loadAllPersons() {
        personsJob?.cancel()
        personsJob = viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            observePersonsUseCase()
                .combine(_searchQuery) { persons, query ->
                    val filtered = persons.filter { it.matchesPerson(query) }
                    persons to filtered
                }
                .collect { (all, filtered) ->
                    _state.update {
                        it.copy(
                            persons = all,
                            filteredPersons = filtered,
                            items = filtered.map { it.toItemUi() }.toSet(),
                            isLoading = false,
                            searchQuery = _searchQuery.value
                        )
                    }
                }
        }
    }

}

data class PersonState(
    val nextChecks: Map<Long, com.kazemieh.common.model.Check> = emptyMap(),
    val activity: Map<Long, RecordActivity> = emptyMap(),
    val persons: List<Person> = emptyList(),
    val filteredPersons: List<Person> = emptyList(),
    val showAddPerson: Boolean = false,
    val isLoading: Boolean = false,
    val initialSelectionIds: Set<Person> = emptySet(),
    val items: Set<ItemUi> = emptySet(),
    val isDeleteShow: Boolean = false,
    val selectedPerson: Person? = null,
    val searchQuery: String = "",
    val isReorderShow: Boolean = false
)

sealed interface PersonIntent {
    data class ObserveActivity(val currency: String) : PersonIntent
    data class SetSelectedPerson(val person: Person) : PersonIntent
    data class SetAllSelectedPersons(val persons: Set<Person>? = null) : PersonIntent
    data object GetAllPerson : PersonIntent
    data class UpdateSearchQuery(val query: String) : PersonIntent
    data object ShowAddPerson : PersonIntent
    data object OnDismiss : PersonIntent
    data class SelectedPerson(val person: Person? = null) : PersonIntent
    data class OnEditClick(val person: Person? = null) : PersonIntent
    data class OnDeleteClick(val person: Person? = null) : PersonIntent
    data object ResetFlags : PersonIntent
    data object OnToggleReorder : PersonIntent
    data class UpdatePositions(val positions: Map<Long, Int>) : PersonIntent
}

sealed interface PersonEffect {
    data object OnDismiss : PersonEffect
    data class OnPersonSelected(val person: Person) : PersonEffect
}

internal fun Person.matchesPerson(query: String) = query.isBlank() ||
    name.contains(query, true) || description?.contains(query, true) == true ||
    phone?.contains(query) == true || relationship?.contains(query, true) == true
