@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.kazemieh.designsystem.component.surface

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
        MoneyText(amount, currency = currency, size = 30, color = MaterialTheme.colorScheme.primary)
        FintrackCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                FintrackBodyMediumText(name)
                ReviewRow(stringResource(Res.string.date), formatCalendarDate(dueDate, LocalCalendarSystem.current))
                source?.let { ReviewRow(stringResource(Res.string.source), it) }
                category?.let { ReviewRow(stringResource(Res.string.category), it) }
            }
        }
        remaining?.let {
            FintrackCard(Modifier.fillMaxWidth()) {
                Column {
                    FintrackBodyMediumText(stringResource(Res.string.review_balance))
                    MoneyText(it, currency = currency, size = 18)
                }
            }
        }
    }
}

@Composable
private fun ReviewRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        FintrackBodyMediumText(label, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        FintrackBodyMediumText(value, modifier = Modifier.weight(2f))
    }
}
