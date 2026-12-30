package com.kazemieh.transaction.ui.add

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.kazemieh.designsystem.component.localizedDigits
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kazemieh.common.separateWithCommas
import com.kazemieh.designsystem.LocalCurrency
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackHeadlineSmallText
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.a11y_delete_digit
import fintrack.core.designsystem.generated.resources.amount
import fintrack.core.designsystem.generated.resources.label_calculator
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AmountReadout(state: AddTransactionState, onIntent: (AddTransactionIntent) -> Unit) {
    val colors = LocalFintrackColors.current
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FintrackBodyMediumText(
                listOf(stringResource(Res.string.amount), LocalCurrency.current.symbol).joinToString(" • "),
                color = colors.text2
            )
            IconButton(
                enabled = !state.isLoading,
                onClick = { onIntent(AddTransactionIntent.ToggleSheet(AddTransactionSheet.Calculator)) }
            ) {
                Icon(Icons.Default.Calculate, stringResource(Res.string.label_calculator), tint = colors.accent)
            }
        }
        val typography = MaterialTheme.typography.displayLarge
        BasicText(
            text = localizedDigits(state.amount.ifBlank { "0" }.separateWithCommas()),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            style = typography.copy(
                color = if (state.isAmountError) MaterialTheme.colorScheme.error else colors.accent,
                textAlign = TextAlign.Center,
                letterSpacing = 0.sp
            ),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = typography.fontSize)
        )
    }
}

private val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "000", "0", null).chunked(3)

@Composable
internal fun AmountKeypad(amount: String, enabled: Boolean, onIntent: (AddTransactionIntent) -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            keys.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { key ->
                        val next = if (key == null) amount.dropLast(1) else
                            (amount + key).trimStart('0').ifEmpty { "0" }
                        Surface(
                            onClick = { onIntent(AddTransactionIntent.SetAmount(next)) },
                            enabled = enabled && next.length <= 12 && next != amount,
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.weight(1f).heightIn(min = 52.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (key == null) {
                                    Icon(Icons.AutoMirrored.Filled.Backspace, stringResource(Res.string.a11y_delete_digit))
                                } else {
                                    FintrackHeadlineSmallText(localizedDigits(key))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
