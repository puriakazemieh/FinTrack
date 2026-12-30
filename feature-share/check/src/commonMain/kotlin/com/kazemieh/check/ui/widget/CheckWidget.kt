package com.kazemieh.check.ui.widget

import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.formatCalendarDate
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.check.ui.list.CheckListViewModel
import com.kazemieh.common.model.CheckStatus
import com.kazemieh.common.toPersianPrice
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackTitleSmallText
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
                icon = Icons.Default.AccountBalanceWallet,
                text = stringResource(Res.string.msg_empty_list)
            )
        } else {
            Column {
                pendingChecks.take(2).forEach { check ->
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        FintrackTitleSmallText(
                            text = check.personName ?: stringResource(Res.string.label_unknown_person),
                            fontWeight = FontWeight.SemiBold
                        )
                        FintrackBodyMediumText(
                            text = stringResource(Res.string.label_toman_date_summary, check.amount.toPersianPrice(), formatCalendarDate(check.dueDate, LocalCalendarSystem.current))
                        )
                    }
                }
            }
        }
    }
}
