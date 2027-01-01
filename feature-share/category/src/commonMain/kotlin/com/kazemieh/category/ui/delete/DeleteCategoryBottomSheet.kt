package com.kazemieh.category.ui.delete


import com.kazemieh.domain.usecase.ObserveCategoriesFlatUseCase
import androidx.compose.runtime.remember
import org.koin.compose.koinInject
import com.kazemieh.domain.usecase.ObserveMostUsedCategoriesUseCase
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
import com.kazemieh.category.ui.list.CategoryPickerBottomSheet
import com.kazemieh.common.model.Category
import com.kazemieh.designsystem.component.bottomsheet.DeleteWithMoveBottomSheetContent
import com.kazemieh.designsystem.component.model.resolveString
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.transaction_delete
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeleteCategoryBottomSheet(
    category: Category,
    viewModel: DeleteCategoryViewModel = koinViewModel(key = "DeleteCategory_${category.id ?: category.name}"),
    onDismiss: () -> Unit,
    deleted: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(category) {
        viewModel.onIntent(DeleteCategoryIntent.SetData(category))
    }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is DeleteCategoryEffect.DeletedTransaction -> {
                    coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
                        if (!sheetState.isVisible) deleted()
                    }
                }

                DeleteCategoryEffect.OnDismiss -> onDismiss()
            }
        }
    }

    DeleteWithMoveBottomSheetContent(
        sheetState = sheetState,
        itemName = category.name,
        itemType = stringResource(Res.string.category_name),
        deleteAllText = stringResource(Res.string.delete_all_transaction),
        moveToAnotherText = stringResource(Res.string.move_to_another_category),
        targetPlaceholderText = stringResource(Res.string.select_category),
        targetValue = state.moveCategory?.name,
        targetShortcuts = {
            val observeMostUsed = koinInject<ObserveMostUsedCategoriesUseCase>()
            val mostUsed by remember(observeMostUsed, category.type) { observeMostUsed(category.type) }
                .collectAsStateWithLifecycle(initialValue = emptyList())
                val observeCategories = koinInject<ObserveCategoriesFlatUseCase>()
                val categories by remember(observeCategories, category.type) { observeCategories(category.type) }
                    .collectAsStateWithLifecycle(initialValue = emptyList())
                val parentIds = categories.mapNotNull { it.parentId }.toSet()
                val leaves = categories.filter { it.id !in parentIds && it.id != category.id && it.parentId != category.id }
                    .associateBy { it.id }
            RecordQuickChoices(
                items = mostUsed.mapNotNull { leaves[it.id] },
                name = { it.name },
                selected = { it.id == state.moveCategory?.id }
            ) { target -> viewModel.onIntent(DeleteCategoryIntent.SetMoveCategory(target)) }
        },
        isDeleteAll = state.isDeleteAllData,
        isTargetError = state.isCategoryError,
        onSelectDeleteAll = { viewModel.onIntent(DeleteCategoryIntent.DeleteAllTransaction) },
        onSelectMove = { viewModel.onIntent(DeleteCategoryIntent.MoveAllTransaction) },
        onPickTarget = { viewModel.onIntent(DeleteCategoryIntent.ShowAllCategoryList) },
        onConfirm = { viewModel.onIntent(DeleteCategoryIntent.Submit) },
        onDismiss = { viewModel.onIntent(DeleteCategoryIntent.Dismiss) },
        confirmButtonText = stringResource(Res.string.confirm),
        dismissButtonText = stringResource(Res.string.cancell_),
    )

    if (state.isCategoryListShow) {
        CategoryPickerBottomSheet(
            transactionType = category.type,
            onCategoryClick = { viewModel.onIntent(DeleteCategoryIntent.SetMoveCategory(it)) },
            onDismiss = { viewModel.onIntent(DeleteCategoryIntent.DismissCategoryList) },
            showEditButton = false,
            excludedCategoryIds = setOfNotNull(category.id)
        )
    }
}
