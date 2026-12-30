package com.kazemieh.installment.ui.add.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.common.toPersianDigits
import com.kazemieh.common.toPersianPrice
import com.kazemieh.designsystem.FintrackGreen
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.*
import androidx.compose.ui.text.input.VisualTransformation
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.CardTone
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun LoanCalculatorCard(
    amount: String,
    installment: String,
    count: String,
    totalPayment: Long,
    totalInterest: Long,
    onAmountChange: (String) -> Unit,
    onInstallmentChange: (String) -> Unit,
    onCountChange: (String) -> Unit,
    onApply: () -> Unit
) {
    val surfaceColors = LocalFintrackColors.current
    var expanded by remember { mutableStateOf(false) }

    FintrackCard(padding = 0.dp) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.Calculate, null, tint = FintrackGreen, modifier = Modifier.size(20.dp))
                    FintrackLabelMediumText(
                        text = stringResource(Res.string.loan_calculator),
                        fontWeight = FontWeight.Bold
                    )
                }
                Icon(
                    if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    null,
                    tint = surfaceColors.text3
                )
            }

            if (expanded) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LoanField(
                            value = amount,
                            label = stringResource(Res.string.loan_amount),
                            onValueChange = onAmountChange,
                            modifier = Modifier.weight(1f),
                            visualTransformation = NumberCommaTransformation()
                        )
                        LoanField(
                            value = count,
                            label = stringResource(Res.string.total_installments),
                            onValueChange = onCountChange,
                            modifier = Modifier.weight(0.6f),
                            visualTransformation = PersianNumberTransformation()
                        )
                    }
                    LoanField(
                        value = installment,
                        label = stringResource(Res.string.installment_amount),
                        onValueChange = onInstallmentChange,
                        visualTransformation = NumberCommaTransformation()
                    )

                    HorizontalDivider(color = surfaceColors.border, thickness = 1.dp)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            FintrackLabelSmallText(
                                text = stringResource(Res.string.loan_total_repayment),
                                color = surfaceColors.text3
                            )
                            FintrackLabelMediumText(text = totalPayment.toPersianPrice() + " " + com.kazemieh.designsystem.LocalCurrency.current.symbol, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            FintrackLabelSmallText(
                                text = stringResource(Res.string.loan_total_interest),
                                color = surfaceColors.text3
                            )
                            FintrackLabelMediumText(text = totalInterest.toPersianPrice() + " " + com.kazemieh.designsystem.LocalCurrency.current.symbol, color = FintrackGreen, fontWeight = FontWeight.Bold)
                        }
                    }

                    val canApply = totalPayment > 0L && (installment.toLongOrNull() ?: 0L) > 0L && (count.toIntOrNull() ?: 0) > 0
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (canApply) MaterialTheme.colorScheme.primaryContainer else surfaceColors.cardSurface)
                            .border(
                                1.dp,
                                if (canApply) FintrackGreen else surfaceColors.border,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable(enabled = canApply) { onApply() }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        FintrackLabelMediumText(
                            text = stringResource(Res.string.loan_apply_to_form),
                            color = if (canApply) FintrackGreen else surfaceColors.text3,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LoanField(
    value: String,
    label: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    val surfaceColors = LocalFintrackColors.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FintrackLabelSmallText(text = label, color = surfaceColors.text3)
        TextField(
            value = value,
            onValueChange = { onValueChange(it.filter { c -> c.isDigit() }) },
            singleLine = true,
            colors = fintrackTextFieldColors(),
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = surfaceColors.text,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Start
            ),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
            visualTransformation = visualTransformation,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                FintrackBodyMediumText(text = "۰".toPersianDigits(), color = surfaceColors.text3)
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
