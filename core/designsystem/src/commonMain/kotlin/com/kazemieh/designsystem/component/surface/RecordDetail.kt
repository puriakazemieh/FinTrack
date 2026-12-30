package com.kazemieh.designsystem.component.surface

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.model.TransactionWithRelations
import com.kazemieh.common.withLRM
import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.EmptyList
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.formatCalendarDate
import com.kazemieh.designsystem.picker.FinTrackIcons
import com.kazemieh.money.Currency
import com.kazemieh.money.MoneyFormatter
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun RecordDetail(
    name: String,
    description: String?,
    onBack: () -> Unit,
    transactions: List<TransactionWithRelations>,
    onTransactionClick: (TransactionWithRelations) -> Unit,
    onEdit: () -> Unit,
    onFilter: () -> Unit,
    onDelete: (() -> Unit)?,
    onAdd: () -> Unit,
    summary: @Composable () -> Unit,
    relatedTitles: List<String>,
    information: @Composable ColumnScope.() -> Unit = {},
    related: @Composable (Int) -> Unit
) {
    var page by rememberSaveable { mutableStateOf(0) }
    var section by rememberSaveable { mutableStateOf(0) }
    val palette = LocalFintrackColors.current
    val inset = LocalSpacing.current.pageInset
    FintrackScreen(title = name, onBack = onBack) {
        Column(Modifier.fillMaxSize()) {
            summary()
            Tabs(listOf(stringResource(Res.string.navigation_transactions),
                stringResource(Res.string.record_commitments), stringResource(Res.string.record_info)),
                page, { page = it }, Modifier.padding(horizontal = inset, vertical = 8.dp))
            Box(Modifier.weight(1f)) {
                when (page) {
                    0 -> LazyColumn(contentPadding = PaddingValues(horizontal = inset, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(Res.string.recent_transactions), Modifier.weight(1f),
                                    color = palette.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                TextButton(onClick = onFilter) {
                                    Text(stringResource(Res.string.view_all), fontSize = 13.sp, color = palette.accent)
                                }
                            }
                        }
                        if (transactions.isEmpty()) item { EmptyList() }
                        if (transactions.size > 0) item {
                            RecordGroup {
                                transactions.take(2).forEach { row ->
                                    RecordTransaction(row) { onTransactionClick(row) }
                                }
                            }
                        }
                        item {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                DetailAction(Icons.Default.Edit, stringResource(Res.string.edit), onEdit)
                                DetailAction(Icons.Default.FilterList, stringResource(Res.string.filter), onFilter)
                                if (onDelete != null) DetailAction(Icons.Default.Delete, stringResource(Res.string.delete), onDelete)
                            }
                        }
                        items((transactions.size - 2).coerceAtLeast(0)) { index ->
                            val row = transactions[index + 2]
                            RecordGroup { RecordTransaction(row) { onTransactionClick(row) } }
                        }
                    }
                    1 -> Column(Modifier.fillMaxSize()) {
                        ScrollableFintrackTabs(relatedTitles, section, { section = it })
                        key(section) { related(section) }
                    }
                    else -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(inset)) {
                        RecordGroup {
                            RecordRow(stringResource(Res.string.record_name), onEdit) { Text(name, color = palette.text) }
                            if (!description.isNullOrBlank()) RecordRow(stringResource(Res.string.description_label)) {
                                Text(description, color = palette.text)
                            }
                            information()
                        }
                    }
                }
            }
            ListAddButton(stringResource(Res.string.check_record_transaction_title), onAdd)
        }
    }
}

@Composable
private fun RowScope.DetailAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    val palette = LocalFintrackColors.current
    FintrackCard(Modifier.weight(1f), onClick = onClick, padding = 12.dp,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(44.dp).background(palette.accentSoft,
                androidx.compose.foundation.shape.RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) {
                Icon(icon, null, Modifier.size(22.dp), tint = palette.accent)
            }
            Text(label, color = palette.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun RecordTransaction(row: TransactionWithRelations, onClick: () -> Unit) {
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
    Row(Modifier.fillMaxWidth().heightIn(min = 62.dp).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(42.dp).background(fill, androidx.compose.foundation.shape.RoundedCornerShape(17.dp)),
            contentAlignment = Alignment.Center) {
            Icon(painterResource(icon.resource), null, Modifier.size(21.dp),
                tint = if (icon.isTintable) ink else Color.Unspecified)
        }
        Column(Modifier.weight(1f)) {
            Text(tx.description?.takeIf { it.isNotBlank() } ?: row.category.name,
                fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                overflow = TextOverflow.Ellipsis, color = palette.text)
            Text(row.source.name + " • " + localizedDigits(formatCalendarDate(tx.timeStamp, LocalCalendarSystem.current)),
                fontSize = 12.sp, color = palette.text2, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Text(amount, Modifier.widthIn(max = 146.dp), fontWeight = FontWeight.Bold, fontSize = 15.sp,
            color = if (expense) androidx.compose.material3.MaterialTheme.colorScheme.error else ink)
    }
}
