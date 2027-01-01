package com.kazemieh.designsystem.component.surface

import com.kazemieh.designsystem.DesignIcons
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.designsystem.LocalCurrency
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.NumberCommaTransformation
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.amount
import fintrack.core.designsystem.generated.resources.entry_amount_unit
import fintrack.core.designsystem.generated.resources.label_amount_with_unit
import fintrack.core.designsystem.generated.resources.label_calculator
import fintrack.core.designsystem.generated.resources.label_required_marker
import fintrack.core.designsystem.generated.resources.label_zero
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
    val focusRequester = remember { FocusRequester() }
    var focusRequested by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (autoFocus && !focusRequested) {
            focusRequester.requestFocus()
            focusRequested = true
        }
    }

    val unit = suffixLabel ?: currency.symbol
    val title = if (label == null) stringResource(Res.string.entry_amount_unit, unit)
        else stringResource(Res.string.label_amount_with_unit, label, unit)
    val ink = when {
        isError -> MaterialTheme.colorScheme.error
        !enabled -> surfaceColors.text2
        else -> surfaceColors.accentDeep
    }
    val style = MaterialTheme.typography.displayLarge.copy(
        fontSize = if (amount.length > 10) 28.sp else 37.sp,
        fontWeight = FontWeight.Bold, color = ink, textAlign = TextAlign.Center
    )
    Column(modifier.fillMaxWidth().padding(vertical = verticalPadding),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(title + if (required) stringResource(Res.string.label_required_marker) else "",
                Modifier.padding(horizontal = 48.dp), color = if (isError) ink else surfaceColors.text2,
                textAlign = TextAlign.Center, fontSize = 14.sp)
            if (onCalcClick != null) {
                IconButton(onClick = onCalcClick, enabled = enabled, modifier = Modifier.align(Alignment.CenterEnd)) {
                    Icon(DesignIcons.Calculator, stringResource(Res.string.label_calculator), tint = surfaceColors.accent)
                }
            }
        }
        BasicTextField(
            value = amount,
            onValueChange = { if (it.length <= 12) onAmountChange(it) },
            visualTransformation = NumberCommaTransformation(),
            enabled = enabled, singleLine = true,
            textStyle = style, cursorBrush = SolidColor(ink),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = keyboardActions,
            modifier = Modifier.fillMaxWidth().focusRequester(focusRequester).semantics { contentDescription = title },
            decorationBox = { field ->
                Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                    if (amount.isEmpty()) Text(stringResource(Res.string.label_zero), style = style)
                    field()
                }
            }
        )
    }
}
