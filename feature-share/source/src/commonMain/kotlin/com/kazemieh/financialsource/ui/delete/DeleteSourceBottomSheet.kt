package com.kazemieh.financialsource.ui.delete

import androidx.compose.runtime.remember
import org.koin.compose.koinInject
import com.kazemieh.domain.usecase.ObserveMostUsedSourcesUseCase
import com.kazemieh.designsystem.component.surface.RecordQuickChoices
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import fintrack.core.designsystem.generated.resources.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.model.Source
import com.kazemieh.designsystem.component.bottomsheet.DeleteWithMoveBottomSheetContent
import com.kazemieh.designsystem.component.model.resolveString
import com.kazemieh.financialsource.ui.list.SourcePickerBottomSheet
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeleteSourceBottomSheet(
    source: Source,
    viewModel: DeleteSourceViewModel = koinViewModel(key = "DeleteSource_${source.id ?: source.name}"),
    onDismiss: () -> Unit,
    deleted: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(source) {
        viewModel.onIntent(DeleteSourceIntent.SetData(source))
    }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is DeleteSourceEffect.DeletedTransaction -> {
                    coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
                        if (!sheetState.isVisible) deleted()
                    }
                }

                DeleteSourceEffect.OnDismiss -> onDismiss()
            }
        }
    }

    DeleteWithMoveBottomSheetContent(
        sheetState = sheetState,
        itemName = source.name,
        itemType = stringResource(Res.string.source_name),
        deleteAllText = stringResource(Res.string.delete_all_transaction),
        moveToAnotherText = stringResource(Res.string.move_to_another_source),
        targetPlaceholderText = stringResource(Res.string.select_source),
        targetValue = state.moveSource?.name,
        targetShortcuts = {
            val observeMostUsed = koinInject<ObserveMostUsedSourcesUseCase>()
            val mostUsed by remember(observeMostUsed) { observeMostUsed() }
                .collectAsStateWithLifecycle(initialValue = emptyList())
            RecordQuickChoices(
                items = mostUsed.filter { it.id != source.id && it.currencyCode == source.currencyCode },
                name = { it.name },
                selected = { it.id == state.moveSource?.id }
            ) { target -> viewModel.onIntent(DeleteSourceIntent.SetMoveSource(target)) }
        },
        isDeleteAll = state.isDeleteAllData,
        isTargetError = state.isSourceError,
        onSelectDeleteAll = { viewModel.onIntent(DeleteSourceIntent.DeleteAllTransaction) },
        onSelectMove = { viewModel.onIntent(DeleteSourceIntent.MoveAllTransaction) },
        onPickTarget = { viewModel.onIntent(DeleteSourceIntent.ShowAllSourceList) },
        onConfirm = { viewModel.onIntent(DeleteSourceIntent.Submit) },
        onDismiss = { viewModel.onIntent(DeleteSourceIntent.Dismiss) },
        confirmButtonText = stringResource(Res.string.confirm),
        dismissButtonText = stringResource(Res.string.cancell_),
    )

    if (state.isSourceListShow) {
        SourcePickerBottomSheet(
            onSourceClick = { viewModel.onIntent(DeleteSourceIntent.SetMoveSource(it)) },
            onDismiss = { viewModel.onIntent(DeleteSourceIntent.DismissSourceList) },
            showEditButton = false,
            excludedSourceIds = setOfNotNull(source.id),
            requiredCurrencyCode = source.currencyCode
        )
    }
}
