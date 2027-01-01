package com.kazemieh.transaction.ui.main

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.component.localizedCurrencyUnit
import com.kazemieh.designsystem.DesignIcons
import fintrack.core.designsystem.generated.resources.show_balance_chart
import fintrack.core.designsystem.generated.resources.hide_balance_chart
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.model.Source
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.withLRM
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.FintrackDisplayLargeText
import com.kazemieh.designsystem.component.FintrackTitleLargeText
import com.kazemieh.designsystem.component.surface.BalanceTrend
import com.kazemieh.designsystem.component.surface.FinancialSummaryCard
import com.kazemieh.financialsource.ui.list.SourceHorizontalList
import com.kazemieh.money.MoneyFormatter
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.balance_total
import fintrack.core.designsystem.generated.resources.setting_hide_balance
import fintrack.core.designsystem.generated.resources.show_balance_action
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun BalanceHero(
    viewModel: TransactionViewModel = koinViewModel(),
    isBalanceVisible: Boolean,
    onToggleVisibility: () -> Unit,
    onAddSourceClick: () -> Unit,
    onSourceClick: (Source) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.onIntent(TransactionIntent.Init) }
    BalanceHeroContent(state, isBalanceVisible, onToggleVisibility, modifier) {
        SourceHorizontalList(onAddSourceClick = onAddSourceClick, onSourceClick = onSourceClick)
    }
}

@Composable
fun BalanceHeroContent(
    state: TransactionState,
    isBalanceVisible: Boolean,
    onToggleVisibility: () -> Unit,
    modifier: Modifier = Modifier,
    sources: @Composable () -> Unit
) {
    val space = LocalSpacing.current
    var showChart by rememberSaveable { mutableStateOf(false) }
    val balance = state.balanceAmount
    val colors = LocalFintrackColors.current

    val canShowChart = isBalanceVisible && balance != null && state.items.isNotEmpty()
    val chartAction = stringResource(if (showChart) Res.string.hide_balance_chart else Res.string.show_balance_chart)
    Column(
        modifier.fillMaxWidth().background(colors.balanceSurface, RoundedCornerShape(22.dp))
            .padding(space.pageInset),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            FintrackTitleLargeText(
                text = stringResource(Res.string.balance_total).trimEnd(':', ' ') + " • " + localizedCurrencyUnit(),
                modifier = Modifier.weight(1f),
                fontSize = 14.sp,
                color = colors.onBalance
            )
            IconButton(onClick = onToggleVisibility, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = if (isBalanceVisible) DesignIcons.Eye else DesignIcons.EyeOff,
                    contentDescription = stringResource(
                        if (isBalanceVisible) Res.string.setting_hide_balance else Res.string.show_balance_action
                    ),
                    modifier = Modifier.size(20.dp),
                    tint = colors.onBalance
                )
            }
        }
        FintrackDisplayLargeText(
            text = when {
                !isBalanceVisible -> "••••••"
                balance == null -> "—"
                else -> localizedDigits(MoneyFormatter.format(balance, includeSymbol = false)).withLRM()
            },
            modifier = Modifier.fillMaxWidth().then(if (canShowChart) Modifier
                .clickable(role = Role.Button) { showChart = !showChart }
                .semantics { contentDescription = chartAction } else Modifier),
            color = colors.onBalance,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold
        )
        if (showChart && canShowChart) {
            val changes = remember(state.items) { state.recentChanges() }
            BalanceTrend(changes)
        }
        androidx.compose.runtime.CompositionLocalProvider(LocalHideBalance provides !isBalanceVisible) {
            sources()
        }
    }
}

private fun TransactionState.recentChanges() =
    items.map { it.transaction }.sortedBy { it.timeStamp }.takeLast(20)
        .runningFold(0L) { net, tx ->
            when (tx.type) {
                TransactionType.INCOME -> net + tx.amount
                TransactionType.EXPENSE -> net - tx.amount
                TransactionType.TRANSFER -> net - tx.amountTransfer
                TransactionType.ALL -> net
            }
        }

@Composable
fun BalancePreview(title: String, viewModel: TransactionViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.onIntent(TransactionIntent.Init) }
    val hidden = LocalHideBalance.current
    val amount = state.balanceAmount
    FinancialSummaryCard(
        title = title,
        titleIcon = {
            Icon(if (hidden) DesignIcons.EyeOff else DesignIcons.Eye,
                null, tint = LocalFintrackColors.current.onBalance)
        },
        value = when {
            hidden -> "••••••"
            amount == null -> "—"
            else -> localizedDigits(MoneyFormatter.format(amount, includeSymbol = false)).withLRM()
        }
    ) {
        if (!hidden && amount != null && state.items.isNotEmpty()) {
            BalanceTrend(remember(state.items) { state.recentChanges() })
        }
    }
}
