package com.kazemieh.designsystem.component.surface

import com.kazemieh.designsystem.DesignIcons
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
    onViewAllTransactions: () -> Unit,
    onDelete: (() -> Unit)?,
    onAdd: () -> Unit,
    summary: @Composable () -> Unit,
    relatedTitles: List<String>,
    monthlyHistory: Boolean = false,
    commitmentPreview: (@Composable (showAll: () -> Unit) -> Unit)? = null,
    commitmentAction: String? = null,
    onCommitmentAction: (() -> Unit)? = null,
    onAddDebt: (() -> Unit)? = null,
    showBasicInformation: Boolean = true,
    information: @Composable ColumnScope.() -> Unit = {},
    related: @Composable (Int) -> Unit
) {
    var page by rememberSaveable { mutableStateOf(if (commitmentPreview == null) 0 else 1) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    val preview = page == 1 && !expanded && commitmentPreview != null
    var section by rememberSaveable { mutableStateOf(0) }
    val relatedTabScroll = rememberScrollState()
    val palette = LocalFintrackColors.current
    val inset = LocalSpacing.current.pageInset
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
    val months = remember(transactions, monthlyHistory, calendar, zone) {
        if (monthlyHistory) transactions.map(::month) else emptyList()
    }
    FintrackScreen(title = name, onBack = onBack, trailingContent = {
        HeaderActionMenu(stringResource(Res.string.entity_actions, name)) { dismiss ->
            ActionMenuItem(stringResource(Res.string.edit), DesignIcons.Pencil) {
                dismiss()
                onEdit()
            }
            if (onDelete != null) {
                ActionMenuItem(stringResource(Res.string.delete), DesignIcons.Trash2, destructive = true) {
                    dismiss()
                    onDelete()
                }
            }
        }
    }) {
        Column(Modifier.fillMaxSize()) {
            summary()
            Tabs(listOf(stringResource(Res.string.navigation_transactions),
                stringResource(Res.string.record_commitments), stringResource(Res.string.record_info)),
                page, { page = it; expanded = false }, Modifier.padding(horizontal = inset, vertical = 8.dp))
            Box(Modifier.weight(1f)) {
                when (page) {
                    0 -> LazyColumn(
                        contentPadding = PaddingValues(horizontal = inset, vertical = if (monthlyHistory) 0.dp else 8.dp)
                    ) {
                        item {
                            Row(
                                Modifier.fillMaxWidth().padding(bottom = if (monthlyHistory) 6.dp else 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val heading = months.firstOrNull()?.let { localizedDigits(it) }
                                    ?: stringResource(Res.string.recent_transactions)
                                Text(heading, Modifier.weight(1f),
                                    color = palette.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                TextButton(onClick = onViewAllTransactions) {
                                    Text(stringResource(Res.string.view_all), fontSize = 13.sp, color = palette.accent)
                                }
                            }
                        }
                        if (transactions.isEmpty()) item { EmptyList() }
                        items(transactions.size, key = { transactions[it].transaction.id }) { index ->
                            val row = transactions[index]
                            val month = months.getOrNull(index)
                            val first = index == 0 || month != months.getOrNull(index - 1)
                            val last = index == transactions.lastIndex || month != months.getOrNull(index + 1)
                            if (first && index > 0 && month != null) {
                                Text(
                                    localizedDigits(month),
                                    Modifier.padding(top = 14.dp, bottom = 8.dp),
                                    color = palette.text, fontSize = 17.sp, fontWeight = FontWeight.Bold
                                )
                            }
                            RecordGroup(first = first, last = last) {
                                TransactionSummary(
                                    row, Modifier.clickable { onTransactionClick(row) }, recent = monthlyHistory
                                )
                            }
                        }
                    }
                    1 -> if (preview && commitmentPreview != null) {
                        Column(Modifier.fillMaxSize().padding(horizontal = inset).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            commitmentPreview { expanded = true }
                        }
                    } else Column(Modifier.fillMaxSize()) {
                        ScrollableFintrackTabs(
                            relatedTitles, section, { section = it },
                            Modifier.padding(horizontal = inset).padding(bottom = 4.dp),
                            scrollState = relatedTabScroll
                        )
                        key(section) { related(section) }
                    }
                    else -> Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(inset)) {
                        RecordGroup {
                            if (showBasicInformation) {
                                RecordRow(stringResource(Res.string.record_name), onEdit) { Text(name, color = palette.text) }
                                if (!description.isNullOrBlank()) {
                                    RecordDescription(stringResource(Res.string.description_label), description)
                                }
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
