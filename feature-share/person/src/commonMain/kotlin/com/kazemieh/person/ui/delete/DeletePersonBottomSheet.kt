package com.kazemieh.person.ui.delete

import androidx.compose.runtime.remember
import org.koin.compose.koinInject
import com.kazemieh.domain.usecase.ObserveMostUsedPersonsUseCase
import com.kazemieh.designsystem.component.surface.RecordQuickChoices
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import com.kazemieh.common.model.Person
import com.kazemieh.designsystem.component.bottomsheet.DeleteWithMoveBottomSheetContent
import com.kazemieh.designsystem.component.model.resolveString
import com.kazemieh.person.ui.list.PersonPickerSingleBottomSheet
import kotlinx.coroutines.launch
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeletePersonBottomSheet(
    viewModel: DeletePersonViewModel = koinViewModel(),
    person: Person,
    onDismiss: () -> Unit,
    deleted: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(person) {
        viewModel.onIntent(DeletePersonIntent.SetData(person))
    }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is DeletePersonEffect.DeletedTransaction -> {
                    coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
                        if (!sheetState.isVisible) deleted()
                    }
                }
                DeletePersonEffect.OnDismiss -> onDismiss()
            }
        }
    }

    DeleteWithMoveBottomSheetContent(
        sheetState = sheetState,
        itemName = person.name,
        itemType = stringResource(Res.string.person_name),
        deleteAllText = stringResource(Res.string.delete_all_transaction),
        moveToAnotherText = stringResource(Res.string.move_to_another_person),
        targetLabel = stringResource(Res.string.person_name).trim(),
        targetPlaceholderText = stringResource(Res.string.select_person),
        targetValue = state.movePerson?.name,
        targetShortcuts = {
            val observeMostUsed = koinInject<ObserveMostUsedPersonsUseCase>()
            val mostUsed by remember(observeMostUsed) { observeMostUsed() }
                .collectAsStateWithLifecycle(initialValue = emptyList())
            RecordQuickChoices(
                items = mostUsed.filter { it.id != person.id },
                name = { it.name },
                selected = { it.id == state.movePerson?.id }
            ) { target -> viewModel.onIntent(DeletePersonIntent.SetMovePerson(target)) }
        },
        isDeleteAll = state.isDeleteAllData,
        isTargetError = state.isPersonError,
        onSelectDeleteAll = { viewModel.onIntent(DeletePersonIntent.DeleteAllTransaction) },
        onSelectMove = { viewModel.onIntent(DeletePersonIntent.MoveAllTransaction) },
        onPickTarget = { viewModel.onIntent(DeletePersonIntent.ShowAllPersonList) },
        onConfirm = { viewModel.onIntent(DeletePersonIntent.Submit) },
        onDismiss = { viewModel.onIntent(DeletePersonIntent.Dismiss) },
        confirmButtonText = stringResource(Res.string.confirm),
        dismissButtonText = stringResource(Res.string.cancell_),
    )

    if (state.isPersonListShow) {
        PersonPickerSingleBottomSheet(
            excludedId = person.id,
            showEditButton = false,
            onPersonClick = { viewModel.onIntent(DeletePersonIntent.SetMovePerson(it)) },
            onDismiss = { viewModel.onIntent(DeletePersonIntent.ShowAllPersonList) }
        )
    }
}
