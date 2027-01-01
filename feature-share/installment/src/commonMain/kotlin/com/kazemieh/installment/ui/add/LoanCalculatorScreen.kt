package com.kazemieh.installment.ui.add

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.surface.FintrackScreen
import com.kazemieh.installment.ui.add.component.LoanCalculatorCard
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.loan_calculator
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun LoanCalculatorScreen(onBack: () -> Unit, viewModel: AddInstallmentViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize()) {
        FintrackScreen(title = stringResource(Res.string.loan_calculator), onBack = onBack) {
            val spacing = LocalSpacing.current
            Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.pageInset, vertical = spacing.medium)) {
                LoanCalculatorCard(state, viewModel::onIntent, standalone = true)
            }
        }
    }
}
