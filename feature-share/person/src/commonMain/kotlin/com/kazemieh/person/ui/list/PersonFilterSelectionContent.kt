package com.kazemieh.person.ui.list

import androidx.compose.runtime.remember
import org.koin.compose.koinInject
import com.kazemieh.designsystem.component.surface.RecordQuickChoices
import com.kazemieh.domain.usecase.ObserveMostUsedPersonsUseCase
import com.kazemieh.designsystem.component.surface.FilterActions
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kazemieh.common.model.Person
import com.kazemieh.designsystem.*
import com.kazemieh.designsystem.component.*
import com.kazemieh.designsystem.component.surface.Chip
import com.kazemieh.person.ui.add.AddPersonBottomSheet
import com.kazemieh.person.ui.delete.DeletePersonBottomSheet
import fintrack.core.designsystem.generated.resources.*
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PersonFilterSelectionContent(
    viewModel: PersonViewModel = koinViewModel(key = "PersonFilterSelectionContent"),
    selectedPersons: Set<Person>,
    isAllSelected: Boolean,
    onSelectionChanged: (Set<Person>, Boolean) -> Unit
) {
    LaunchedEffect(Unit) {
        viewModel.onIntent(PersonIntent.GetAllPerson)
    }

    val surfaceColors = LocalFintrackColors.current
    val state by viewModel.state.collectAsStateWithLifecycle()

    val observeMostUsed = koinInject<ObserveMostUsedPersonsUseCase>()
    val mostUsed by remember(observeMostUsed) { observeMostUsed() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val available = state.persons.associateBy { it.id }
    val fullSet = state.persons.toSet()
    val currentSelection = if (isAllSelected) fullSet else selectedPersons
    val onToggle: (Person) -> Unit = { item ->
        val next = if (item in currentSelection) currentSelection - item else currentSelection + item
        val all = next.size == fullSet.size
        onSelectionChanged(if (all) emptySet() else next, all)
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterActions(
            all = isAllSelected,
            onToggleAll = {
                val all = state.persons.toSet()
                onSelectionChanged(if (isAllSelected) emptySet() else all, !isAllSelected)
            },
            onAdd = { viewModel.onIntent(PersonIntent.ShowAddPerson) }
        )
        RecordQuickChoices(
            items = mostUsed.mapNotNull { available[it.id] },
            name = { it.name },
            selected = { !isAllSelected && it in selectedPersons },
            onSelect = onToggle
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            state.persons.forEach { person ->
                val active = !isAllSelected && selectedPersons.contains(person)
                Chip(
                    active = active,
                    filledSelection = true,
                    onClick = { onToggle(person) },
                    onLongClick = { viewModel.onIntent(PersonIntent.OnEditClick(person)) }
                ) {
                    FintrackLabelSmallText(
                        text = person.name,
                        color = if (active) surfaceColors.onAction else surfaceColors.text
                    )
                }
            }
        }
    }

    if (state.showAddPerson) {
        AddPersonBottomSheet(
            selectedPerson = state.selectedPerson,
            onDismiss = { viewModel.onIntent(PersonIntent.ShowAddPerson) },
            setPerson = { viewModel.onIntent(PersonIntent.SetSelectedPerson(it)) }
        )
    }

    if (state.isDeleteShow && state.selectedPerson != null) {
        DeletePersonBottomSheet(
            person = state.selectedPerson!!,
            onDismiss = { viewModel.onIntent(PersonIntent.OnDeleteClick()) },
            deleted = { viewModel.onIntent(PersonIntent.OnDeleteClick()) }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRow(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable () -> Unit
) {
    androidx.compose.foundation.layout.FlowRow(
        modifier = modifier,
        horizontalArrangement = horizontalArrangement,
        verticalArrangement = verticalArrangement,
        content = { content() }
    )
}
