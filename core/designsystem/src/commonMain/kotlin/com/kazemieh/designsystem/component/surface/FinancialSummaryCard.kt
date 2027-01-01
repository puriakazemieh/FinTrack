package com.kazemieh.designsystem.component.surface

import com.kazemieh.designsystem.component.localizedCurrencyUnit
import com.kazemieh.designsystem.component.localizedDigits
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.currentFontFamily
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackDisplayLargeText

@Composable
fun FinancialSummaryCard(
    title: String,
    value: String,
    unit: String? = localizedCurrencyUnit(),
    modifier: Modifier = Modifier,
    titleIcon: (@Composable () -> Unit)? = null,
    valueContent: (@Composable () -> Unit)? = null,
    details: @Composable ColumnScope.() -> Unit = {}
) {
    val colors = LocalFintrackColors.current
    Column(
        modifier.fillMaxWidth().background(colors.balanceSurface, MaterialTheme.shapes.large)
            .padding(LocalSpacing.current.pageInset),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FintrackBodyMediumText(listOfNotNull(title, unit).joinToString(" • "),
                modifier = Modifier.weight(1f), color = colors.onBalance)
            titleIcon?.invoke()
        }
        if (valueContent == null) {
            FintrackDisplayLargeText(
                localizedDigits(value),
                style = MaterialTheme.typography.displayLarge.copy(
                    color = colors.onBalance,
                    fontFamily = currentFontFamily(),
                    textDirection = TextDirection.Ltr
                )
            )
        } else valueContent()
        details()
    }
}
