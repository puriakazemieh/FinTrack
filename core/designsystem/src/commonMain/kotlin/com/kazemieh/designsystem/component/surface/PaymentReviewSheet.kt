@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.kazemieh.designsystem.component.surface

import com.kazemieh.designsystem.component.localizedCurrencyUnit
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.component.FintrackDisplayLargeText
import com.kazemieh.money.MoneyFormatter
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.formatCalendarDate
import com.kazemieh.money.Currency
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
fun PaymentReviewSheet(
    title: String,
    name: String,
    amount: Long,
    currency: Currency,
    dueDate: Long,
    source: String?,
    action: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    category: String? = null,
    remaining: Long? = null
) {
    SheetFrame(
        title = title,
        onDismiss = onDismiss,
        primaryButtonText = action,
        onPrimaryClick = onConfirm
    ) {
        val colors = LocalFintrackColors.current
        val hidden = LocalHideBalance.current
        val date = localizedDigits(formatCalendarDate(dueDate, LocalCalendarSystem.current))
        val amountText = if (hidden) "••••••" else localizedDigits(MoneyFormatter.format(amount, currency, false))
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (remaining == null) {
                FintrackCard(Modifier.fillMaxWidth(), padding = 12.dp) {
                    WidgetRecord(
                        title = name,
                        subtitle = date,
                        icon = DesignIcons.Repeat,
                        value = if (hidden) amountText else "$amountText ${localizedCurrencyUnit(currency)}"
                    )
                }
            } else {
                FintrackBodyMediumText(stringResource(Res.string.entry_amount_unit, localizedCurrencyUnit(currency)), color = colors.text2)
                FintrackDisplayLargeText(amountText, color = colors.accent)
            }
            if (remaining != null || source != null || category != null) {
                FintrackCard(Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        if (remaining != null) {
                            ReviewRow(stringResource(Res.string.label_title), name)
                            ReviewRow(stringResource(Res.string.date), date)
                        }
                        source?.let { ReviewRow(stringResource(Res.string.entry_source), it) }
                        category?.let { ReviewRow(stringResource(Res.string.category), it) }
                    }
                }
            }
            if (remaining != null) {
                val balance = if (hidden) "••••••" else localizedDigits(MoneyFormatter.format(remaining, currency, false)) + " " + localizedCurrencyUnit(currency)
                FintrackCard(Modifier.fillMaxWidth(), tone = CardTone.Strong) {
                    FintrackBodyMediumText(
                        text = "${stringResource(Res.string.review_balance)} • $balance",
                        color = colors.accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun ReviewRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        FintrackBodyMediumText(label, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        FintrackBodyMediumText(value, modifier = Modifier.weight(2f), textAlign = TextAlign.End, fontWeight = FontWeight.SemiBold)
    }
}
