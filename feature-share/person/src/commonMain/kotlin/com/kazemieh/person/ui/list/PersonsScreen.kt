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
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.component.surface.ToolTone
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
    var managing by remember { mutableStateOf(false) }
    val incoming = stringResource(Res.string.debt_tab_receivable)
    val outgoing = stringResource(Res.string.debt_tab_payable)

    ReorderableEntityScaffold(
        title = stringResource(Res.string.persons),
        onBack = onBack,
        isReorderMode = state.isReorderShow,
        menuIcon = DesignIcons.Ellipsis,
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
                onManage = { managing = true },
                onReorder = { viewModel.onIntent(PersonIntent.OnToggleReorder) },
                title = stringResource(Res.string.persons),
                query = state.searchQuery,
                onQueryChange = { viewModel.onIntent(PersonIntent.UpdateSearchQuery(it)) },
                onAddClick = { viewModel.onIntent(PersonIntent.ShowAddPerson) },
                showActions = !state.isReorderShow,
                isReorderMode = state.isReorderShow,
                onMove = { from, to ->
                    reorderedList = reorderedList.moveVisible(state.searchQuery, from, to)
                },
                onFilterClick = onNavigateToTransactions?.let { callback ->
                    { item ->
                        state.persons.find { it.id == item.id }?.let { callback(it) }
                    }
                },
                items = reorderedList.filter { it.matchesPerson(state.searchQuery) }.mapIndexed { index, person ->
                    val total = state.activity[person.id]
                    val check = state.nextChecks[person.id]?.takeIf { total == null }
                    EntityItem(
                        id = person.id ?: 0,
                        name = person.name,
                        sub = when {
                            total != null -> if (total.incoming) incoming else outgoing
                            check != null -> stringResource(if (check.isIncoming) Res.string.person_incoming else Res.string.person_outgoing)
                            else -> person.relationship
                        },
                        badge = when {
                            total == null && check == null -> null
                            hidden -> "••••••"
                            else -> (total?.amount ?: check?.amount)?.let { localizedDigits(it.toPersianPrice()) } ?: "—"
                        },
                        tone = if (index % 2 == 0) ToolTone.Default else ToolTone.Insights,
                        symbol = if (person.iconId == null) DesignIcons.User else null,
                        showBadgeBackground = false,
                        iconId = person.iconId,
                        colorId = person.colorId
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

        if (managing) PersonManageBottomSheet(
            onDismiss = { managing = false },
            onNavigateToTransactions = onNavigateToTransactions
        )

        if (state.showAddPerson) {
            AddPersonBottomSheet(
                selectedPerson = state.selectedPerson,
                onNavigateToTransactions = onNavigateToTransactions,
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

internal fun List<Person>.moveVisible(query: String, from: Int, to: Int): List<Person> {
    val visible = filter { it.matchesPerson(query) }.toMutableList()
    visible.add(to, visible.removeAt(from))
    val rows = visible.iterator()
    return map { if (it.matchesPerson(query)) rows.next() else it }
}
