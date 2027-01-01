package com.kazemieh.backup_export.ui

import com.kazemieh.designsystem.component.FintrackButton
import androidx.compose.runtime.saveable.rememberSaveable
import com.kazemieh.designsystem.component.localizedDigits
import org.jetbrains.compose.resources.StringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.*
import com.kazemieh.designsystem.component.SnackbarController
import com.kazemieh.designsystem.component.surface.*
import fintrack.core.designsystem.generated.resources.*
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ExportSheet(
    viewModel: BackupExportViewModel = koinViewModel(),
    filter: com.kazemieh.common.model.TransactionFilterParams? = null,
    onClose: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val spacing = LocalSpacing.current
    val calendar = LocalCalendarSystem.current
    LaunchedEffect(calendar, filter) { viewModel.onIntent(BackupExportIntent.Configure(calendar, filter)) }

    LaunchedEffect(Unit) {
        viewModel.effect.collectLatest { effect ->
            when (effect) {
                is BackupExportEffect.ShowMessage -> {
                    SnackbarController.showMessage(effect.message)
                }
            }
        }
    }

    SheetFrame(
        onDismiss = onClose,
        title = stringResource(Res.string.plan_export)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(spacing.medium)
        ) {
            Spacer(modifier = Modifier.height(spacing.small))

            if (state.filter == filter) ExportOptions(state, viewModel::onIntent)
            Spacer(modifier = Modifier.height(spacing.large))
        }
    }
}

private enum class ExportFormat(val title: StringResource, val description: StringResource, val intent: BackupExportIntent) {
    CSV(Res.string.export_csv_title, Res.string.export_csv_desc, BackupExportIntent.ExportCsv),
    EXCEL(Res.string.export_excel_title, Res.string.export_excel_desc, BackupExportIntent.ExportExcel),
    PDF(Res.string.export_pdf_title, Res.string.export_pdf_desc, BackupExportIntent.ExportPdf),
    JSON(Res.string.export_fintrack_file, Res.string.export_fintrack_desc, BackupExportIntent.ExportJson)
}

@Composable
fun ExportOptions(state: BackupExportState, onIntent: (BackupExportIntent) -> Unit) {
    var format by rememberSaveable { mutableStateOf(ExportFormat.CSV.name) }
    val selected = ExportFormat.valueOf(format)
    val colors = LocalFintrackColors.current
    Column(verticalArrangement = Arrangement.spacedBy(LocalSpacing.current.large)) {
        val primary = listOf(ExportFormat.CSV, ExportFormat.PDF)
        var advanced by rememberSaveable { mutableStateOf(false) }
        Tabs(primary.map { stringResource(it.title) }, primary.indexOf(selected), {
            if (!state.isLoading) format = primary[it].name
        })
        if (selected != ExportFormat.JSON) {
            FintrackCard(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    var open by remember { mutableStateOf(false) }
                    val filter = state.filter
                    if (filter != null) {
                        val dates = listOfNotNull(filter.fromTimestamp, filter.toTimestamp?.minus(1))
                            .map { localizedDigits(formatCalendarDate(it, state.calendar)) }.distinct()
                        Text(stringResource(Res.string.label_range) + " • " +
                            dates.joinToString(" – ").ifEmpty { stringResource(Res.string.range_all) })
                    } else Box {
                        TextButton(onClick = { open = true }, enabled = !state.isLoading) {
                            Text(stringResource(Res.string.export_range_label) + " • " + stringResource(state.selectedRange.labelRes))
                        }
                        DropdownMenu(open, { open = false }) {
                            DateRange.entries.forEach { range ->
                                DropdownMenuItem({ Text(stringResource(range.labelRes)) }, {
                                    open = false
                                    onIntent(BackupExportIntent.ChangeRange(range))
                                })
                            }
                        }
                    }
                    Text(localizedDigits(stringResource(Res.string.export_total_count, state.transactionCount)))
                    val units = state.currencies.map {
                        com.kazemieh.designsystem.component.localizedCurrencyUnit(com.kazemieh.money.Currency.valueOf(it))
                    }
                    if (units.isNotEmpty()) Text(stringResource(Res.string.label_currency) + " • " + units.joinToString())
                }
            }
            FintrackCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text(stringResource(Res.string.plan_names), Modifier.weight(1f))
                    Switch(state.includePeople, { onIntent(BackupExportIntent.ShowPeople(it)) }, enabled = !state.isLoading)
                }
            }
        }
        TextButton(onClick = { advanced = !advanced }) { Text(stringResource(Res.string.settings_more)) }
        if (advanced) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOfNotNull(ExportFormat.EXCEL, ExportFormat.JSON.takeIf { state.filter == null }).forEach { option ->
                Chip(active = option == selected, filledSelection = true, enabled = !state.isLoading,
                    onClick = { format = option.name }) {
                    Text(stringResource(option.title), color = if (option == selected) colors.onAction else colors.text)
                }
            }
        }
        if (selected !in primary) Text(stringResource(selected.description))
        FintrackButton(
            text = stringResource(Res.string.export_create_file),
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.isLoading,
            onClick = { onIntent(selected.intent) }
        )
        if (state.isLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
    }
}
