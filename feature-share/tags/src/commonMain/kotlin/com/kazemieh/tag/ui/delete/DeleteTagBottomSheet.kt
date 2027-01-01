package com.kazemieh.tag.ui.delete

import androidx.compose.runtime.remember
import org.koin.compose.koinInject
import com.kazemieh.domain.usecase.ObserveMostUsedTagsUseCase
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
import com.kazemieh.common.model.Tag
import com.kazemieh.designsystem.component.bottomsheet.DeleteWithMoveBottomSheetContent
import com.kazemieh.designsystem.component.model.resolveString
import com.kazemieh.tag.ui.list.TagPickerSingleBottomSheet
import fintrack.core.designsystem.generated.resources.*
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeleteTagBottomSheet(
    viewModel: DeleteTagViewModel = koinViewModel(),
    tag: Tag,
    onDismiss: () -> Unit,
    deleted: () -> Unit
) {

    val state by viewModel.state.collectAsStateWithLifecycle()

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(tag) {
        viewModel.onIntent(DeleteTagIntent.SetData(tag))
    }


    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {

                is DeleteTagEffect.DeletedTransaction -> {
                    coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
                        if (!sheetState.isVisible) {
                            deleted()
                        }
                    }
                }

                DeleteTagEffect.OnDismiss -> onDismiss()
            }
        }
    }


    DeleteWithMoveBottomSheetContent(
        sheetState = sheetState,
        itemName = tag.name,
        itemType = stringResource(Res.string.tag_name),
        deleteAllText = stringResource(Res.string.delete_all_transaction),
        moveToAnotherText = stringResource(Res.string.move_to_another_tag),
        targetLabel = stringResource(Res.string.tag_name).trim(),
        targetPlaceholderText = stringResource(Res.string.select_tag),
        targetValue = state.moveTag?.name,
        targetShortcuts = {
            val observeMostUsed = koinInject<ObserveMostUsedTagsUseCase>()
            val mostUsed by remember(observeMostUsed) { observeMostUsed() }
                .collectAsStateWithLifecycle(initialValue = emptyList())
            RecordQuickChoices(
                items = mostUsed.filter { it.id != tag.id },
                name = { it.name },
                selected = { it.id == state.moveTag?.id }
            ) { target -> viewModel.onIntent(DeleteTagIntent.SetMoveTag(target)) }
        },
        isDeleteAll = state.isDeleteAllData,
        isTargetError = state.isTagError,
        onSelectDeleteAll = { viewModel.onIntent(DeleteTagIntent.DeleteAllTransaction) },
        onSelectMove = { viewModel.onIntent(DeleteTagIntent.MoveAllTransaction) },
        onPickTarget = { viewModel.onIntent(DeleteTagIntent.ShowAllTagList) },
        onConfirm = { viewModel.onIntent(DeleteTagIntent.Submit) },
        onDismiss = { viewModel.onIntent(DeleteTagIntent.Dismiss) },

        confirmButtonText = stringResource(Res.string.confirm),
        dismissButtonText = stringResource(Res.string.cancell_),
    )

    if (state.isTagListShow) {
        TagPickerSingleBottomSheet(
            excludedId = tag.id,
            showEditButton = false,
            onTagClick = { viewModel.onIntent(DeleteTagIntent.SetMoveTag(it)) },
            onDismiss = { viewModel.onIntent(DeleteTagIntent.ShowAllTagList) }
        )
    }

}
