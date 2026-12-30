package com.kazemieh.backup_export.ui

import com.kazemieh.designsystem.component.FintrackButton
import androidx.compose.runtime.saveable.rememberSaveable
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
    onClose: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val spacing = LocalSpacing.current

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
        title = stringResource(Res.string.export_title),
        sub = stringResource(Res.string.export_total_count, state.transactionCount)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.medium)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(spacing.medium)
        ) {
            Spacer(modifier = Modifier.height(spacing.small))

            ExportOptions(state, viewModel::onIntent)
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
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ExportFormat.entries.forEach { option ->
                Chip(
                    active = option == selected,
                    filledSelection = true,
                    enabled = !state.isLoading,
                    onClick = { format = option.name }
                ) {
                    Text(stringResource(option.title), color = if (option == selected) colors.onAction else colors.text)
                }
            }
        }
        FintrackCard(padding = 16.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(selected.description), color = colors.text)
                Text(stringResource(Res.string.export_range_label), color = colors.text, style = MaterialTheme.typography.titleSmall)
                // CSV and JSON always use the complete export in BackupManager.
                if (selected == ExportFormat.EXCEL || selected == ExportFormat.PDF) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DateRange.entries.forEach { range ->
                            val active = state.selectedRange == range
                            Chip(
                                active = active,
                                filledSelection = true,
                                enabled = !state.isLoading,
                                onClick = { onIntent(BackupExportIntent.ChangeRange(range)) }
                            ) {
                                Text(stringResource(range.labelRes), color = if (active) colors.onAction else colors.text)
                            }
                        }
                    }
                } else {
                    Text(stringResource(DateRange.ALL.labelRes), color = colors.text2)
                }
            }
        }
        FintrackButton(
            text = stringResource(Res.string.export_create_file),
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.isLoading,
            onClick = { onIntent(selected.intent) }
        )
        if (state.isLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
    }
}
