package com.kazemieh.designsystem.component.surface

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.model.TransactionWithRelations
import com.kazemieh.common.withLRM
import com.kazemieh.common.util.DateUtils
import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.component.ContentText
import androidx.compose.material3.LocalTextStyle
import com.kazemieh.designsystem.formatCalendarDate
import com.kazemieh.designsystem.picker.FinTrackIcons
import com.kazemieh.money.Currency
import com.kazemieh.money.MoneyFormatter
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

@Composable
fun TransactionSummary(
    row: TransactionWithRelations,
    modifier: Modifier = Modifier,
    recent: Boolean = false,
    groupedByDate: Boolean = false
) {
    val palette = LocalFintrackColors.current
    val tx = row.transaction
    val expense = tx.type == TransactionType.EXPENSE
    val (ink, fill) = when (tx.type) {
        TransactionType.EXPENSE -> ToolTone.Debt
        TransactionType.TRANSFER -> ToolTone.Assets
        else -> ToolTone.Default
    }.iconColors()
    val icon = FinTrackIcons.findIcon(row.category.iconId)
    val amount = if (LocalHideBalance.current) "••••••" else localizedDigits(
        MoneyFormatter.format(
            amount = if (expense && tx.amount > 0) -tx.amount else tx.amount,
            currency = Currency.valueOf(tx.currencyCode),
            includeSymbol = tx.currencyCode != activityCurrencyCode(),
            showPositiveSign = tx.type == TransactionType.INCOME
        )
    ).withLRM()
    Row(modifier.fillMaxWidth().heightIn(min = 62.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(42.dp).background(fill, androidx.compose.foundation.shape.RoundedCornerShape(17.dp)),
            contentAlignment = Alignment.Center) {
            Icon(painterResource(icon.resource), null, Modifier.size(21.dp),
                tint = if (icon.isTintable) ink else Color.Unspecified)
        }
        Column(Modifier.weight(1f)) {
            if (tx.relatedDebtId != null) {
                Text(stringResource(if (tx.type == TransactionType.INCOME)
                    Res.string.transaction_credit_collection else Res.string.transaction_debt_payment),
                    fontSize = 12.sp, color = ink)
            }
            ContentText(
                tx.description?.takeIf { it.isNotBlank() } ?: row.category.name,
                Modifier.fillMaxWidth(),
                style = LocalTextStyle.current.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                color = palette.text
            )
            val route = row.sourceEnd?.takeIf { tx.type == TransactionType.TRANSFER }?.let {
                val arrow = if (LocalLayoutDirection.current == LayoutDirection.Rtl) " ← " else " → "
                row.source.name + arrow + it.name
            } ?: row.source.name
            val fullDate = localizedDigits(formatCalendarDate(tx.timeStamp, LocalCalendarSystem.current))
            val time = localizedDigits(DateUtils.timeOfDay(tx.timeStamp))
            val subtitle = if (recent || groupedByDate) {
                val zone = TimeZone.currentSystemDefault()
                val today = Clock.System.now().toLocalDateTime(zone).date
                val day = Instant.fromEpochMilliseconds(tx.timeStamp).toLocalDateTime(zone).date
                val date = when (today.toEpochDays().toLong() - day.toEpochDays().toLong()) {
                    0L -> stringResource(Res.string.today)
                    1L -> stringResource(Res.string.yesterday)
                    else -> if (groupedByDate) "" else fullDate
                }
                listOf(route, "$date $time".trim()).joinToString(" • ")
            } else {
                val category = row.category.name.takeIf { !tx.description.isNullOrBlank() && it != tx.description }
                listOfNotNull(category, route, fullDate, time).joinToString(" • ")
            }
            Text(subtitle,
                fontSize = 12.sp, color = palette.text2, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Text(amount, Modifier.widthIn(max = 146.dp), fontWeight = FontWeight.Bold, fontSize = 15.sp,
            color = if (expense) androidx.compose.material3.MaterialTheme.colorScheme.error else ink)
    }
}
