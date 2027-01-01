package com.kazemieh.designsystem.component.surface

import com.kazemieh.designsystem.DesignIcons
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import com.kazemieh.designsystem.CalendarSystem
import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.jalali.JalaliCalendar
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.common.model.TransactionWithRelations
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.EmptyList
import fintrack.core.designsystem.generated.resources.*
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
    monthlyHistory: Boolean = false,
    commitmentPreview: (@Composable (showAll: () -> Unit) -> Unit)? = null,
    commitmentAction: String? = null,
    onCommitmentAction: (() -> Unit)? = null,
    onAddDebt: (() -> Unit)? = null,
    information: @Composable ColumnScope.() -> Unit = {},
    related: @Composable (Int) -> Unit
) {
    var page by rememberSaveable { mutableStateOf(if (commitmentPreview == null) 0 else 1) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    val preview = page == 1 && !expanded && commitmentPreview != null
    var section by rememberSaveable { mutableStateOf(0) }
    val palette = LocalFintrackColors.current
    val inset = LocalSpacing.current.pageInset
    var showActions by remember { mutableStateOf(false) }
    val calendar = LocalCalendarSystem.current
    val zone = TimeZone.currentSystemDefault()
    fun month(row: TransactionWithRelations): String {
        val timestamp = row.transaction.timeStamp
        return when (calendar) {
            CalendarSystem.JALALI -> JalaliCalendar.fromTimestamp(timestamp, zone).let { "${it.monthString} ${it.year}" }
            CalendarSystem.GREGORIAN -> Instant.fromEpochMilliseconds(timestamp).toLocalDateTime(zone).let {
                "${it.monthNumber.toString().padStart(2, '0')} / ${it.year}"
            }
        }
    }
    val actions: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DetailAction(DesignIcons.Pencil, stringResource(Res.string.edit), onEdit)
            DetailAction(DesignIcons.ListFilter, stringResource(Res.string.filter), onFilter)
            if (onDelete != null) DetailAction(DesignIcons.Trash2, stringResource(Res.string.delete), onDelete)
        }
    }
    if (showActions) EntityActionsBottomSheet(name, isDefault = onDelete == null,
        onDismiss = { showActions = false }, onEdit = onEdit, onDelete = onDelete ?: {}, onFilter = onFilter)
    FintrackScreen(title = name, onBack = onBack, trailingContent = {
        if (monthlyHistory) IconButton(onClick = { showActions = true }) {
            Icon(DesignIcons.Ellipsis, stringResource(Res.string.entity_actions, name), tint = palette.text)
        }
    }) {
        Column(Modifier.fillMaxSize()) {
            summary()
            Tabs(listOf(stringResource(Res.string.navigation_transactions),
                stringResource(Res.string.record_commitments), stringResource(Res.string.record_info)),
                page, { page = it; expanded = false }, Modifier.padding(horizontal = inset, vertical = 8.dp))
            Box(Modifier.weight(1f)) {
                when (page) {
                    0 -> LazyColumn(contentPadding = PaddingValues(horizontal = inset, vertical = if (monthlyHistory) 0.dp else 8.dp),
                        verticalArrangement = Arrangement.spacedBy(if (monthlyHistory) 6.dp else 10.dp)) {
                        item {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                val heading = if (monthlyHistory && transactions.isNotEmpty())
                                    localizedDigits(month(transactions.first())) else stringResource(Res.string.recent_transactions)
                                Text(heading, Modifier.weight(1f),
                                    color = palette.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                TextButton(onClick = onFilter) {
                                    Text(stringResource(Res.string.view_all), fontSize = 13.sp, color = palette.accent)
                                }
                            }
                        }
                        if (transactions.isEmpty()) item { EmptyList() }
                        val count = when {
                            transactions.size < 2 -> transactions.size
                            monthlyHistory && month(transactions[0]) != month(transactions[1]) -> 1
                            else -> 2
                        }
                        if (count > 0) item {
                            RecordGroup {
                                transactions.take(count).forEach { row ->
                                    TransactionSummary(row, Modifier.clickable { onTransactionClick(row) }, recent = monthlyHistory)
                                }
                            }
                        }
                        item {
                            actions()
                        }
                        items(transactions.size - count) { index ->
                            val row = transactions[index + count]
                            if (monthlyHistory && month(row) != month(transactions[index + count - 1])) {
                                Text(localizedDigits(month(row)), Modifier.padding(vertical = 8.dp),
                                    color = palette.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            }
                            RecordGroup { TransactionSummary(row, Modifier.clickable { onTransactionClick(row) }, recent = monthlyHistory) }
                        }
                    }
                    1 -> if (preview && commitmentPreview != null) {
                        Column(Modifier.fillMaxSize().padding(horizontal = inset).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            commitmentPreview { expanded = true }
                            actions()
                        }
                    } else Column(Modifier.fillMaxSize()) {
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
            if (preview && commitmentAction != null && onCommitmentAction != null) {
                ListAddButton(commitmentAction, onCommitmentAction)
            } else if (page == 1 && section == 0 && onAddDebt != null) {
                ListAddButton(stringResource(Res.string.add_debt), onAddDebt)
            } else ListAddButton(stringResource(Res.string.check_record_transaction_title), onAdd)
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
