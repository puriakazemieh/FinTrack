package com.kazemieh.fixed_expense.ui.widget

import androidx.compose.foundation.combinedClickable
import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.formatCalendarDayAndMonth
import com.kazemieh.common.model.RecurrenceType
import com.kazemieh.designsystem.component.localizedDigits
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.common.util.DateUtils
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.component.surface.WidgetRecord
import com.kazemieh.designsystem.component.surface.widgetAmount
import com.kazemieh.designsystem.component.surface.WidgetCard
import com.kazemieh.designsystem.component.surface.WidgetEmptyState
import com.kazemieh.fixed_expense.ui.list.FixedExpenseListViewModel
import com.kazemieh.fixed_expense.ui.list.FixedExpenseListIntent
import com.kazemieh.fixed_expense.ui.list.FixedExpenseListEffect
import com.kazemieh.fixed_expense.ui.component.FixedExpensePostingAction
import com.kazemieh.fixed_expense.ui.component.FixedExpenseRepeatConfirmation
import com.kazemieh.designsystem.component.model.resolveString
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun FixedExpenseWidget(
    onMore: () -> Unit,
    onMenu: () -> Unit = {},
    onAdd: () -> Unit = {},
    onEdit: (Long) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: FixedExpenseListViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // A posted one-time expense remains visible so its explicit repeat action is reachable.
    val activeExpenses = state.expenses.filter { expense ->
        expense.isActive || state.postingStatuses[expense.id]?.let { status ->
            status.hasPrimaryPosting && state.dateRange?.let { range ->
                status.periodDueDate in range.start..range.end
            } != false
        } == true
    }
    // Soonest due first — the ones the user is about to pay are the most useful to see.
    val upcoming = activeExpenses.sortedBy { it.nextDueDate }

    var showMoreItems by remember { mutableStateOf(false) }
    var expandedExpenseId by remember { mutableStateOf<Long?>(null) }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is FixedExpenseListEffect.ShowMessage -> snackbar.showSnackbar(effect.message.resolveString())
            }
        }
    }

    Box(modifier) {
        WidgetCard(
            dashboard = true,
            title = stringResource(Res.string.dashboard_fixed_expenses),
            onMore = onMore,
            onMenu = onMenu,
            onAdd = onAdd,
            modifier = Modifier
        ) {
            if (activeExpenses.isEmpty()) {
                WidgetEmptyState(
                    icon = Icons.Default.EventRepeat,
                    text = stringResource(Res.string.fixed_expense_empty)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val itemsToShow = if (showMoreItems) 10 else 5
                    upcoming.take(itemsToShow).forEach { expense ->
                        Column {
                            WidgetRecord(
                                title = expense.title.takeIf { it.isNotBlank() }
                                    ?: expense.categoryName ?: stringResource(Res.string.label_unknown),
                                subtitle = localizedDigits(formatCalendarDayAndMonth(expense.nextDueDate, LocalCalendarSystem.current)) +
                                    " • " + stringResource(when (expense.recurrence) {
                                        RecurrenceType.DAILY -> Res.string.frequency_daily
                                        RecurrenceType.WEEKLY -> Res.string.frequency_weekly
                                        RecurrenceType.MONTHLY -> Res.string.frequency_monthly
                                        RecurrenceType.YEARLY -> Res.string.frequency_yearly
                                        RecurrenceType.CUSTOM -> Res.string.custom_date
                                        else -> Res.string.recurrence_none
                                    }),
                                icon = DesignIcons.Repeat,
                                value = widgetAmount(expense.amount, expense.currencyCode),
                                modifier = Modifier.combinedClickable(
                                    onClick = { onEdit(expense.id) },
                                    onLongClickLabel = stringResource(Res.string.more_details),
                                    onLongClick = { expandedExpenseId = if (expandedExpenseId == expense.id) null else expense.id }
                                )
                            )
                            if (expandedExpenseId == expense.id) FixedExpensePostingAction(
                                status = state.postingStatuses[expense.id],
                                busy = expense.id in state.postingIds,
                                enabled = state.postingIds.isEmpty(),
                                statusFailed = state.postingStatusFailed,
                                feedback = state.postingMessages[expense.id],
                                failed = expense.id in state.postingFailures,
                                onRegister = { viewModel.onIntent(FixedExpenseListIntent.RegisterAsTransaction(expense)) },
                                compact = true
                            )
                        }
                    }

                    if (upcoming.size > 5 && !showMoreItems) {
                        TextButton(
                            onClick = { showMoreItems = true },
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.height(32.dp).align(Alignment.Start)
                        ) {
                            FintrackLabelSmallText(
                                text = stringResource(Res.string.more_details),
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
        state.repeatConfirmation?.let { command ->
            FixedExpenseRepeatConfirmation(
                command = command,
                busy = command.expense.id in state.postingIds,
                error = state.postingMessages[command.expense.id].takeIf { command.expense.id in state.postingFailures },
                onDismiss = { viewModel.onIntent(FixedExpenseListIntent.DismissRepeat) },
                onConfirm = { viewModel.onIntent(FixedExpenseListIntent.ConfirmRepeat) }
            )
        }
    }
}
