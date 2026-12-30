package com.kazemieh.check.ui.widget

import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.component.surface.WidgetRecord
import com.kazemieh.designsystem.component.surface.widgetAmount
import com.kazemieh.designsystem.component.surface.ToolTone
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.formatCalendarDate
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.kazemieh.check.ui.list.CheckListViewModel
import com.kazemieh.common.model.CheckStatus
import com.kazemieh.designsystem.component.surface.WidgetCard
import com.kazemieh.designsystem.component.surface.WidgetEmptyState
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun CheckWidget(
    onMore: () -> Unit,
    onMenu: () -> Unit = {},
    onAdd: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: CheckListViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val pendingChecks = state.checks.filter { it.status == CheckStatus.PENDING }

    WidgetCard(
        title = stringResource(Res.string.title_ongoing_checks_label),
        onMore = onMore,
        onMenu = onMenu,
        onAdd = onAdd,
        modifier = modifier
    ) {
        if (pendingChecks.isEmpty()) {
            WidgetEmptyState(
                icon = DesignIcons.Banknote,
                text = stringResource(Res.string.msg_empty_list)
            )
        } else {
            Column {
                pendingChecks.take(2).forEach { check ->
                    val type = if (check.isIncoming) Res.string.label_incoming_check else Res.string.label_outgoing_check
                    WidgetRecord(
                        title = check.personName ?: stringResource(Res.string.label_unknown_person),
                        subtitle = stringResource(type) + " • " +
                            localizedDigits(formatCalendarDate(check.dueDate, LocalCalendarSystem.current)),
                        icon = DesignIcons.Banknote,
                        tone = if (check.isIncoming) ToolTone.Default else ToolTone.Debt,
                        value = widgetAmount(check.amount, check.currencyCode),
                        valueColor = if (check.isIncoming) androidx.compose.material3.MaterialTheme.colorScheme.primary
                            else androidx.compose.material3.MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
