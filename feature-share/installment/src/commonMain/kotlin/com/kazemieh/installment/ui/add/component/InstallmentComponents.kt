package com.kazemieh.installment.ui.add.component

import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.material3.Button
import androidx.compose.runtime.saveable.rememberSaveable
import com.kazemieh.installment.ui.add.AddInstallmentState
import com.kazemieh.installment.ui.add.AddInstallmentIntent
import com.kazemieh.designsystem.LocalCurrency
import com.kazemieh.designsystem.component.localizedDigits
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kazemieh.common.toPersianPrice
import com.kazemieh.designsystem.FintrackGreen
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.*
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.CardTone
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun LoanCalculatorCard(
    state: AddInstallmentState,
    onIntent: (AddInstallmentIntent) -> Unit,
    standalone: Boolean = false
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val palette = LocalFintrackColors.current
    val currency = LocalCurrency.current.symbol
    val focus = LocalFocusManager.current
    val valid = state.loanTotalPayment > 0L && (state.loanCount.toIntOrNull() ?: 0) > 0
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!standalone) {
            FintrackCard(padding = 0.dp, onClick = { expanded = !expanded }) {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Default.Calculate, null, tint = palette.accent)
                    FintrackBodyMediumText(stringResource(Res.string.loan_calculator), Modifier.weight(1f), fontWeight = FontWeight.Bold)
                    Icon(if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, null)
                }
            }
        }
        if (standalone || expanded) {
            FintrackCard(padding = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    LoanField(state.loanAmount, stringResource(Res.string.loan_amount), currency) {
                        onIntent(AddInstallmentIntent.SetLoanAmount(it))
                    }
                    LoanField(state.loanCount, stringResource(Res.string.total_installments), null) {
                        onIntent(AddInstallmentIntent.SetLoanCount(it))
                    }
                    LoanField(state.loanInstallmentAmount, stringResource(Res.string.installment_amount), currency) {
                        onIntent(AddInstallmentIntent.SetLoanInstallmentAmount(it))
                    }
                }
            }
            FintrackCard(padding = 16.dp, tone = CardTone.Strong) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    LoanMetric(stringResource(Res.string.loan_total_repayment), state.loanTotalPayment, currency)
                    HorizontalDivider(color = palette.border)
                    LoanMetric(stringResource(Res.string.loan_total_interest), state.loanTotalInterest, currency)
                    if (state.showMismatchWarning && state.loanAmount.isNotEmpty() && state.loanCount.isNotEmpty()) {
                        FintrackBodySmallText(
                            stringResource(if (state.loanTotalPayment == 0L && state.loanInstallmentAmount.isNotEmpty())
                                Res.string.loan_overflow else Res.string.msg_installment_mismatch),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            if (!standalone) {
                Button(
                    onClick = {
                        focus.clearFocus()
                        onIntent(AddInstallmentIntent.ApplyLoanCalculator)
                        expanded = false
                    },
                    enabled = valid, shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                ) {
                    FintrackBodyMediumText(stringResource(Res.string.loan_apply_to_form), color = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }
    }
}

@Composable
private fun LoanMetric(title: String, amount: Long, currency: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        FintrackBodyMediumText(title, Modifier.weight(1f))
        FintrackBodyMediumText(amount.toPersianPrice() + " " + currency, fontWeight = FontWeight.Bold,
            color = LocalFintrackColors.current.accent, modifier = Modifier.weight(1.3f, fill = false))
    }
}

@Composable
private fun LoanField(value: String, label: String, currency: String?, change: (String) -> Unit) {
    val colors = LocalFintrackColors.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FintrackLabelMediumText(label, color = colors.text2)
        BasicTextField(
            value = value,
            onValueChange = { input ->
                val digits = input.filter(Char::isDigit).map { it.digitToInt() }.joinToString("")
                if (digits.isEmpty() || (if (currency == null) digits.toIntOrNull() != null else digits.toLongOrNull() != null)) change(digits)
            },
            modifier = Modifier.fillMaxWidth().border(1.dp, colors.border, MaterialTheme.shapes.medium),
            singleLine = true,
            textStyle = MaterialTheme.typography.titleMedium.copy(color = colors.text),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(colors.accent),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
            visualTransformation = if (currency == null) PersianNumberTransformation() else NumberCommaTransformation(),
            decorationBox = { editor ->
                Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        if (value.isEmpty()) FintrackBodyMediumText(localizedDigits("0"), color = colors.text3)
                        editor()
                    }
                    if (currency != null) FintrackLabelMediumText(currency, color = colors.text2)
                }
            }
        )
    }
}

@Composable
fun TitledInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    singleLine: Boolean,
    keyboardType: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier
) {
    val surfaceColors = LocalFintrackColors.current
    FintrackCard(padding = 14.dp, modifier = modifier, tone = CardTone.Strong) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FintrackLabelSmallText(text = label, color = surfaceColors.text3)
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = surfaceColors.text,
                    fontWeight = FontWeight.SemiBold
                ),
                keyboardOptions = KeyboardOptions(
                    imeAction = if (singleLine) ImeAction.Next else ImeAction.Default,
                    keyboardType = keyboardType
                ),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(FintrackGreen),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { innerTextField ->
                    Box {
                        if (value.isEmpty()) {
                            FintrackBodyMediumText(text = placeholder, color = surfaceColors.text3)
                        }
                        innerTextField()
                    }
                }
            )
        }
    }
}

@Composable
fun PickerValue(
    label: String,
    color: Color,
    icon: Any? = null
) {
    val surfaceColors = LocalFintrackColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FintrackBodyMediumText(
            text = label,
            fontWeight = FontWeight.SemiBold,
            color = surfaceColors.text
        )
        when (icon) {
            is org.jetbrains.compose.resources.DrawableResource -> {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = surfaceColors.text3,
                    modifier = Modifier.size(16.dp)
                )
            }

            is ImageVector -> {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = surfaceColors.text3,
                    modifier = Modifier.size(16.dp)
                )
            }

            else -> {
                Icon(
                    painter = painterResource(Res.drawable.ic_1),
                    contentDescription = null,
                    tint = surfaceColors.text3,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}
