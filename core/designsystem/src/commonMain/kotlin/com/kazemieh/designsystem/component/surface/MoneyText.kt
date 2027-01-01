package com.kazemieh.designsystem.component.surface

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import com.kazemieh.designsystem.component.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.designsystem.LocalCurrency
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.currentFontFamily
import com.kazemieh.money.Currency
import com.kazemieh.money.MoneyFormatter
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.currency_toman
import org.jetbrains.compose.resources.stringResource

/**
 * 2.1 T — money / number display
 */
@Composable
fun MoneyText(
    amount: Long,
    modifier: Modifier = Modifier,
    currency: Currency = LocalCurrency.current,
    size: Int = 13,
    weight: FontWeight = FontWeight.W500,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    val hidden = LocalHideBalance.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom
    ) {
        FintrackTitleMediumText(
            text = if (hidden) "••••••" else MoneyFormatter.format(amount, currency, false),
            style = MaterialTheme.typography.titleMedium.copy(
                color = color,
                fontSize = size.sp,
                fontWeight = weight,
                fontFamily = currentFontFamily(),
                textDirection = TextDirection.Ltr
            )
        )
        FintrackLabelSmallText(
            text = currency.symbol,
            fontSize = (size * 0.55).sp,
            fontWeight = FontWeight.W400,
            color = color,
            modifier = Modifier.padding(start = 5.dp, bottom = 2.dp)
        )
    }
}
