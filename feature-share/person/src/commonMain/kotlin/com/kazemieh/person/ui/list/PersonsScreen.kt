package com.kazemieh.person.ui.list

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.toPersianPrice
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.component.surface.activityCurrencyCode
import com.kazemieh.designsystem.component.surface.currentActivityWindow
import fintrack.core.designsystem.generated.resources.*
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.material.icons.filled.Person
import androidx.compose.ui.Modifier
import com.kazemieh.common.model.Person
import com.kazemieh.designsystem.component.surface.EntityItem
import com.kazemieh.designsystem.component.surface.EntityList
import com.kazemieh.designsystem.component.surface.ReorderableEntityScaffold
import com.kazemieh.person.ui.add.AddPersonBottomSheet
import com.kazemieh.person.ui.delete.DeletePersonBottomSheet
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PersonsScreen(
    onNavigateToDetail: (Person) -> Unit,
    onBack: () -> Unit,
    onNavigateToTransactions: ((Person) -> Unit)? = null,
    viewModel: PersonViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var reorderedList by remember(state.persons) { mutableStateOf(state.persons) }

    LaunchedEffect(Unit) {
        viewModel.onIntent(PersonIntent.GetAllPerson)
    }

    val currency = activityCurrencyCode()
    val hidden = LocalHideBalance.current

    LaunchedEffect(viewModel, currency) {
        viewModel.onIntent(PersonIntent.ObserveActivity(currency))
    }
    val incoming = stringResource(Res.string.debt_tab_receivable)
    val outgoing = stringResource(Res.string.debt_tab_payable)

    ReorderableEntityScaffold(
        title = stringResource(Res.string.persons),
        onBack = onBack,
        isReorderMode = state.isReorderShow,
        onStartReorder = { viewModel.onIntent(PersonIntent.OnToggleReorder) },
        onConfirmReorder = {
            val positions = reorderedList.mapIndexed { index, person ->
                person.id!! to index
            }.toMap()
            viewModel.onIntent(PersonIntent.UpdatePositions(positions))
            viewModel.onIntent(PersonIntent.OnToggleReorder)
        }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            EntityList(
                addLabel = stringResource(Res.string.title_new_person),
                dockAddButton = true,
                onReorder = { viewModel.onIntent(PersonIntent.OnToggleReorder) },
                title = stringResource(Res.string.persons),
                query = state.searchQuery,
                onQueryChange = { viewModel.onIntent(PersonIntent.UpdateSearchQuery(it)) },
                onAddClick = { viewModel.onIntent(PersonIntent.ShowAddPerson) },
                showActions = !state.isReorderShow,
                isReorderMode = state.isReorderShow,
                onMove = { from, to ->
                    reorderedList = reorderedList.toMutableList().apply {
                        add(to, removeAt(from))
                    }
                },
                onFilterClick = onNavigateToTransactions?.let { callback ->
                    { item ->
                        state.persons.find { it.id == item.id }?.let { callback(it) }
                    }
                },
                items = reorderedList.filter {
                    it.name.contains(state.searchQuery, ignoreCase = true) ||
                            it.description?.contains(state.searchQuery, ignoreCase = true) == true
                }.map {
                    val total = state.activity[it.id]
                    EntityItem(
                        id = it.id ?: 0,
                        name = it.name,
                        sub = total?.let { row -> if (row.incoming) incoming else outgoing } ?: it.description,
                        badge = total?.let { row -> if (hidden) "••••••" else row.amount?.toPersianPrice() ?: "—" },
                        tone = com.kazemieh.designsystem.component.surface.ToolTone.Default,
                        symbol = androidx.compose.material.icons.Icons.Default.Person,
                        showBadgeBackground = false,
                        iconId = 1,
                        colorId = 1
                    )
                },
                onEditClick = { item ->
                    state.persons.find { it.id == item.id }?.let {
                        viewModel.onIntent(PersonIntent.OnEditClick(it))
                    }
                },
                onDeleteClick = { item ->
                    state.persons.find { it.id == item.id }?.let {
                        viewModel.onIntent(PersonIntent.OnDeleteClick(it))
                    }
                },
                onItemClick = { item ->
                    state.persons.find { it.id == item.id }?.let { onNavigateToDetail(it) }
                },
            )
        }

        if (state.showAddPerson) {
            AddPersonBottomSheet(
                selectedPerson = state.selectedPerson,
                onDismiss = { viewModel.onIntent(PersonIntent.ResetFlags) },
                setPerson = { viewModel.onIntent(PersonIntent.SetSelectedPerson(it)) }
            )
        }

        if (state.isDeleteShow && state.selectedPerson != null) {
            DeletePersonBottomSheet(
                person = state.selectedPerson!!,
                onDismiss = { viewModel.onIntent(PersonIntent.ResetFlags) },
                deleted = { viewModel.onIntent(PersonIntent.ResetFlags) }
            )
        }
    }
}
