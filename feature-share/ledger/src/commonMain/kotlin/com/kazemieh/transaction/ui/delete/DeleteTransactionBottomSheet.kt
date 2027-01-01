package com.kazemieh.transaction.ui.delete

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.model.TransactionWithRelations
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import com.kazemieh.designsystem.component.bottomsheet.DeleteBottomSheet
import org.koin.compose.viewmodel.koinViewModel


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeleteTransactionBottomSheet(
    viewModel: DeleteTransactionViewModel = koinViewModel(),
    transactionWithRelations: TransactionWithRelations? = null,
    onDismiss: () -> Unit,
    transactionDeleted: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(transactionWithRelations?.transaction?.id) {
        viewModel.onIntent(DeleteTransactionIntent.SetData(transactionWithRelations))
    }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                DeleteTransactionEffect.DeletedTransaction -> {
                    sheetState.hide()
                    transactionDeleted()
                }

                DeleteTransactionEffect.OnDismiss -> {
                    sheetState.hide()
                    onDismiss()
                }
            }
        }
    }

    val state by viewModel.state.collectAsStateWithLifecycle()
    DeleteBottomSheet(
        title = stringResource(Res.string.delete_transaction_title),
        warning = transactionDeletionWarning(transactionWithRelations?.transaction),
        confirmButtonText = stringResource(Res.string.btn_delete_transaction),
        confirmButtonColors = transactionDeleteButtonColors(),
        messageContent = transactionWithRelations?.let { saved ->
            { TransactionRemovalSummary(saved) }
        },
        dismissClicked = { viewModel.onIntent(DeleteTransactionIntent.OnDismiss) },
        confirmClicked = { viewModel.onIntent(DeleteTransactionIntent.Submit) },
        sheetState = sheetState,
        confirmEnabled = !state.isLoading && transactionWithRelations != null,
        dismissEnabled = !state.isLoading,
        isLoading = state.isLoading
    )
}
