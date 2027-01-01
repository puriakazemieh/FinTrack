package com.kazemieh.designsystem.component.surface

import com.kazemieh.designsystem.DesignIcons
import androidx.compose.foundation.clickable
import com.kazemieh.common.separateWithCommas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.designsystem.LocalCurrency
import com.kazemieh.designsystem.LocalFintrackColors
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.amount
import fintrack.core.designsystem.generated.resources.entry_amount_unit
import fintrack.core.designsystem.generated.resources.label_amount_with_unit
import fintrack.core.designsystem.generated.resources.label_calculator
import fintrack.core.designsystem.generated.resources.label_required_marker
import org.jetbrains.compose.resources.stringResource

@Composable
fun LargeAmountCard(
    amount: String,
    onAmountChange: (String) -> Unit,
    onCalcClick: (() -> Unit)?,
    label: String? = null,
    suffixLabel: String? = null,
    required: Boolean = true,
    autoFocus: Boolean = true,
    enabled: Boolean = true,
    isError: Boolean = false,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    modifier: Modifier = Modifier,
    verticalPadding: androidx.compose.ui.unit.Dp = 8.dp
) {
    val surfaceColors = LocalFintrackColors.current
    val currency = LocalCurrency.current
    val entry = rememberNumberEntryState()
    val open = rememberOpenNumberEntry(entry)
    val calcEntry = rememberNumberEntryState()
    val openCalculator = rememberOpenNumberEntry(calcEntry)

    val unit = suffixLabel ?: currency.symbol
    val title = if (label == null) stringResource(Res.string.entry_amount_unit, unit)
        else stringResource(Res.string.label_amount_with_unit, label, unit)
    val ink = when {
        isError -> MaterialTheme.colorScheme.error
        !enabled -> surfaceColors.text2
        else -> surfaceColors.accentDeep
    }
    Column(modifier.fillMaxWidth().padding(vertical = verticalPadding),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(title + if (required) stringResource(Res.string.label_required_marker) else "",
                Modifier.padding(horizontal = 48.dp), color = if (isError) ink else surfaceColors.text2,
                textAlign = TextAlign.Center, fontSize = 14.sp)
            IconButton(onClick = onCalcClick ?: openCalculator, enabled = enabled, modifier = Modifier.align(Alignment.CenterEnd)) {
                Icon(DesignIcons.Calculator, stringResource(Res.string.label_calculator), tint = surfaceColors.accent)
            }
        }
        NumericReadout(
            value = amount.ifBlank { "0" }.separateWithCommas(),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(enabled = enabled, onClick = open)
                .semantics { contentDescription = title }
        )
    }
    NumberEntrySheet(entry, title, amount, onAmountChange, maxLength = 12)
    NumberEntrySheet(calcEntry, title, amount, onAmountChange, maxLength = 12, startWithCalculator = true)
}
