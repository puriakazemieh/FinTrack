package com.kazemieh.installment.ui.add.component

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kazemieh.common.toPersianPrice
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.LocalCurrency
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.component.*
import com.kazemieh.designsystem.component.surface.*
import com.kazemieh.installment.ui.add.AddInstallmentIntent
import com.kazemieh.installment.ui.add.AddInstallmentState
import com.kazemieh.money.Currency
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun LoanCalculatorCard(
    state: AddInstallmentState,
    onIntent: (AddInstallmentIntent) -> Unit,
    standalone: Boolean = false
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val colors = LocalFintrackColors.current
    val currency = state.currencyCode?.let(Currency::valueOf) ?: LocalCurrency.current
    val unit = localizedCurrencyUnit(currency)
    val hidden = LocalHideBalance.current
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (!standalone) {
            FintrackCard(Modifier.fillMaxWidth(), padding = 0.dp, onClick = { expanded = !expanded }) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(DesignIcons.Calculator, null, Modifier.size(21.dp), tint = colors.accent)
                    FintrackTitleSmallText(stringResource(Res.string.loan_calculator), Modifier.weight(1f),
                        fontWeight = FontWeight.Bold)
                    Icon(if (expanded) DesignIcons.ChevronUp else DesignIcons.ChevronDown, null,
                        Modifier.size(18.dp), tint = colors.text2)
                }
            }
        }
        if (standalone || expanded) {
            FinancialSummaryCard(
                title = stringResource(Res.string.loan_total_repayment),
                value = if (hidden) "••••••" else state.loanTotalPayment.toPersianPrice(),
                unit = unit,
                titleIcon = { Icon(DesignIcons.Calculator, null, tint = colors.onBalance) }
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FintrackLabelMediumText(stringResource(Res.string.loan_total_interest),
                        modifier = Modifier.weight(1f), color = colors.onBalance)
                    FintrackLabelMediumText(
                        if (hidden) "••••••" else localizedDigits(state.loanTotalInterest.toPersianPrice()) + " " + unit,
                        color = colors.onBalance, fontWeight = FontWeight.SemiBold
                    )
                }
            }
            RecordGroup {
                LoanField(state.loanAmount, stringResource(Res.string.loan_amount), currencyAmount = true) {
                    onIntent(AddInstallmentIntent.SetLoanAmount(it))
                }
                LoanField(state.loanCount, stringResource(Res.string.total_installments), currencyAmount = false) {
                    onIntent(AddInstallmentIntent.SetLoanCount(it))
                }
                LoanField(state.loanInstallmentAmount, stringResource(Res.string.installment_amount), currencyAmount = true) {
                    onIntent(AddInstallmentIntent.SetLoanInstallmentAmount(it))
                }
            }
            if (state.loanHasRemainder || state.loanHasOverflow) {
                FintrackInlineFeedback(
                    text = stringResource(if (state.loanHasOverflow) Res.string.loan_overflow
                        else Res.string.msg_installment_mismatch),
                    modifier = Modifier.fillMaxWidth(),
                    isError = state.loanHasOverflow
                )
            }
            if (!standalone) {
                FintrackButton(
                    text = stringResource(Res.string.loan_apply_to_form),
                    onClick = {
                        focus.clearFocus()
                        keyboard?.hide()
                        onIntent(AddInstallmentIntent.ApplyLoanCalculator)
                        expanded = false
                    },
                    enabled = state.loanTotalPayment > 0L && (state.loanCount.toIntOrNull() ?: 0) > 0,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp)
                )
            }
        }
    }
}

@Composable
private fun LoanField(value: String, label: String, currencyAmount: Boolean, change: (String) -> Unit) {
    RecordInput(
        label = label,
        value = value,
        keyboard = KeyboardType.Number,
        allowNumberCalculator = currencyAmount,
        placeholder = stringResource(Res.string.label_zero),
        transformation = if (currencyAmount) NumberCommaTransformation() else PersianNumberTransformation(),
        showKeyboardOnRowTap = true
    ) { input ->
        val digits = input.filter(Char::isDigit).map(Char::digitToInt).joinToString("")
        if (digits.isEmpty() || if (currencyAmount) digits.toLongOrNull() != null else digits.toIntOrNull() != null) {
            change(digits)
        }
    }
}
