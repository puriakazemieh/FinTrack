package com.kazemieh.transaction.ui.add

import com.kazemieh.designsystem.component.localizedCurrencyUnit
import com.kazemieh.designsystem.component.surface.NumberKeypad
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.kazemieh.designsystem.component.localizedDigits
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kazemieh.common.separateWithCommas
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.entry_amount_unit
import fintrack.core.designsystem.generated.resources.transaction_amount_positive
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AmountReadout(state: AddTransactionState) {
    val colors = LocalFintrackColors.current
    Column(
        Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        FintrackBodyMediumText(
            if (state.isAmountError) stringResource(Res.string.transaction_amount_positive)
            else stringResource(Res.string.entry_amount_unit, localizedCurrencyUnit()),
            color = if (state.isAmountError) MaterialTheme.colorScheme.error else colors.text2
        )
        val typography = MaterialTheme.typography.displayLarge
        BasicText(
            text = localizedDigits(state.amount.ifBlank { "0" }.separateWithCommas()),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            style = typography.copy(
                color = if (state.isAmountError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer,
                textAlign = TextAlign.Center,
                fontSize = 37.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 48.sp,
                letterSpacing = 0.sp
            ),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = 37.sp)
        )
    }
}

@Composable
internal fun AmountKeypad(amount: String, enabled: Boolean, onIntent: (AddTransactionIntent) -> Unit) {
    NumberKeypad(
        isKeyEnabled = { key -> enabled && amount.afterKey(key) != amount },
        onKey = { key -> onIntent(AddTransactionIntent.AmountKey(key)) }
    )
}
