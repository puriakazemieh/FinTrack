package com.kazemieh.transaction.ui.component

import androidx.compose.foundation.lazy.itemsIndexed
import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.formatCalendarDate
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.kazemieh.designsystem.component.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import fintrack.core.designsystem.generated.resources.*
import androidx.compose.ui.unit.dp
import com.kazemieh.common.model.TransactionWithRelations
import com.kazemieh.designsystem.component.EmptyList
import com.kazemieh.transaction.ui.main.TransactionState
import org.jetbrains.compose.resources.stringResource

fun LazyListScope.transactionListContent(
    state: TransactionState,
    onDelete: (TransactionWithRelations) -> Unit = {},
    onEdit: (TransactionWithRelations) -> Unit = {},
    onRetryRefresh: () -> Unit = {},
    onRetryAppend: () -> Unit = {},
) {
    val isEmpty = state.items.isEmpty()

    if (state.isRefreshing && isEmpty) {
        item {
            Box(
                modifier = Modifier.fillParentMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }
        return
    }

    if (state.refreshError != null && isEmpty) {
        item {
            Box(
                modifier = Modifier.fillParentMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    FintrackBodyMediumText(text = stringResource(Res.string.label_error_with_msg, state.refreshError.orEmpty()))
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onRetryRefresh) { FintrackBodyMediumText(stringResource(Res.string.label_retry)) }
                }
            }
        }
        return
    }

    // ===== Empty =====
    if (isEmpty) {
        item {
            Box(
                modifier = Modifier.fillParentMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                EmptyList(stringResource(Res.string.transaction))
            }
        }
        return
    }

    // ===== Items =====
    itemsIndexed(
        items = state.items,
        key = { _, row -> row.transaction.id }
    ) { index, row ->
        val calendar = LocalCalendarSystem.current
        val day = formatCalendarDate(row.transaction.timeStamp, calendar)
        val previous = state.items.getOrNull(index - 1)
        if (previous == null || formatCalendarDate(previous.transaction.timeStamp, calendar) != day) {
            FintrackTitleMediumText(
                text = localizedDigits(day),
                modifier = Modifier.padding(vertical = 12.dp)
            )
        }
        SwipeableTxRow(item = row, onClick = onEdit, onEdit = onEdit, onDelete = onDelete)
        Spacer(Modifier.height(8.dp))
    }

    // ===== Append Loading =====
    if (state.isAppending) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }
    }

    // ===== Append Error =====
    if (state.appendError != null) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                FintrackBodyMediumText(text = stringResource(Res.string.label_error_with_msg, state.appendError.orEmpty()))
                Spacer(Modifier.height(10.dp))
                Button(onClick = onRetryAppend) { FintrackBodyMediumText(stringResource(Res.string.label_retry)) }
            }
        }
    }
}
